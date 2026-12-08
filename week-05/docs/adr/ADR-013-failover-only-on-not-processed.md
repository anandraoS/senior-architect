# ADR-013: Fail over to the next provider only after NOT_PROCESSED, never after UNKNOWN or a decline; no blind retry of a charge

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. `FailoverTest` (7 tests), `ProviderContractTest` (14 tests per adapter) and scenario S05-04 are PREDICTED to pass, not run. Limits: 17 section 8 items 2, 8 and 13 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-strategy-for-methods-routing-and-fees.md), [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md), [ADR-006](ADR-006-decorators-for-timeout-and-metrics.md), [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [ADR-012](ADR-012-unknown-state-and-reconciliation.md).

## Context

### Business context

CardCo is down at 14:02. The shop has a second card provider (ZenPay, flat fee INR 10, registered only when listed in `payplay.providers.enabled`). Routing the shopper's INR 999.00 to ZenPay saves the sale. But if CardCo was not down at all, only slow, and had already charged the card, sending the same payment to ZenPay charges the shopper twice, with two different providers, and no single ledger shows both. Failover is a conditional act: it is right only when the first provider is known to have done nothing.

The same reasoning rules out the other tempting resilience move, retrying the charge. Week 12 adds retries and circuit breakers for calls that are safe to repeat; a charge is the textbook call that is not safe unless the callee deduplicates, and Walletly in this project does not.

### Functional requirements

- Candidates come from a `RoutingStrategy`: `BY_METHOD` (one candidate: the first capable provider ascending by name), `FAILOVER` (every capable provider ascending by name), `LOWEST_FEE` (one candidate with the lowest `feeFor(amount)`, ties by name). A provider hint always routes to that provider alone in every mode.
- The core walks the candidates in order and moves from candidate N to N+1 only when candidate N answered NOT_PROCESSED ("the provider certainly did nothing") and N+1 exists. It then publishes `payment.failover` with the detail `<from>-><to> after <code>`.
- UNKNOWN (ambiguous, for example a timeout) and DECLINED (a definitive business "no") never fail over. ACCEPTED_PENDING (async accepted) stays PENDING.
- A NOT_PROCESSED answer from the last candidate fails the payment: trigger `PROVIDER_FAILURE`, `failureCode` equal to the result code (for example `provider_down`).
- `SENT` (CREATED to PENDING) is applied once, for the first candidate, even when several are tried. `Payment.provider()` always names the candidate that was tried last, and reconciliation asks that provider (ADR-012).

### Non-functional requirements

- Safe by default: with `BY_METHOD` (the default) there is exactly one candidate and no failover exists at all; failover is opt-in per configuration (`--routing FAILOVER`) and per runtime switch (`POST /lab/config?routing=FAILOVER`).
- The classification (NOT_PROCESSED versus UNKNOWN) is made once, in the adapter, by the vendor's own knowledge (ADR-005); the core only reads the outcome.
- No retry loop, no circuit breaker, no jitter: deliberately not built (brief section 8).

### Constraints

- The simulated vendors define "certainly did nothing" precisely: `VendorMode DOWN` and the `error` keyword make every call throw the vendor's own connection exception BEFORE anything is recorded (`CardCoUnavailableException`, `WalletlyDownException`, `UpiNetUnreachableException`, `ZenPayConnectionException`). Everything else that goes wrong is ambiguous.
- Only CARD has two providers (cardco, zenpay); UPI and WALLET have one each, so failover is demonstrable only for cards.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Fail over only on NOT_PROCESSED; UNKNOWN and DECLINED stop the walk (chosen) | Yes | Cannot double charge through failover. Costs some lost sales during partial outages (ambiguous cases wait for reconciliation). |
| B. Fail over on any non-APPROVED outcome | Yes | Maximum sales saved; a timed-out `late` charge becomes two charges, and a decline becomes a card-testing aid (try every provider until one says yes). |
| C. Fail over on UNKNOWN too, after a status query of the first provider | Yes | Better recovery in principle; a status query can also time out, and the decision logic and its races (the first provider charges after the query) grow. A candidate for a later design with a real vendor contract. |
| D. Blind retry of the same provider (same merchant reference) | Yes | Safe only for providers that deduplicate by reference; CardCo, UpiNet and ZenPay do, Walletly does not (`theSameMerchantReferenceChargedTwiceFollowsTheVendorsIdempotency`). A policy that depends on each vendor's behaviour is fragile. |
| E. Circuit breaker that stops sending to a provider after N failures | Yes | Complements A; belongs to Week 12. Without a breaker, every request to a down provider pays one fast failure (a refused connection), which is cheap here. |
| F. No failover at all | Yes | Simplest and safest; a single provider outage is a total outage for the method. The default `BY_METHOD` is exactly this. |
| G. Parallel charge to two providers, keep the first answer | Yes | Fast; guarantees double charge attempts. Rejected outright for money. |
| H. Ask the customer to retry | Yes | Always available as the fallback for UNKNOWN; the order guard then answers 409 `payment_in_progress` until the first payment is resolved (ADR-011). |

Selection criteria, in order: (1) never two charges for one order through the gateway's own action, (2) a certain failure may be routed around, (3) the rule is visible in one place, (4) the decision does not depend on a vendor's idempotency, (5) testable with a scripted fake and with the real simulators.

## Decision

Option A, with `BY_METHOD` as the default routing.

- Outcome vocabulary: [ProviderResult.Outcome](../../src/main/java/com/senior/payplay/port/ProviderResult.java) has five values. The Javadoc is the contract: NOT_PROCESSED "the provider certainly did nothing (safe to fail over)", UNKNOWN "ambiguous, for example a timeout: the charge may exist".
- Classification lives in the adapters and the guard, never in the core: `AbstractProviderAdapter.failure` maps the vendor's own connection exception to NOT_PROCESSED `provider_down` for charge and refund (and to UNKNOWN `provider_down` for a status query), and any other runtime exception to UNKNOWN `provider_error`; `TimeoutGuardProvider` maps a timeout to UNKNOWN `provider_timeout` and a closed executor to NOT_PROCESSED `provider_closed`; an adapter that does not serve a method answers NOT_PROCESSED `unsupported_method`.
- The decision is one `if` in [PaymentService.charge](../../src/main/java/com/senior/payplay/core/PaymentService.java): after each `candidate.charge(request)`, `if (result.outcome() == NOT_PROCESSED && hasNext)` publish `payment.failover` and `continue`; otherwise `applyOutcome` and return. `applyOutcome` maps APPROVED to `PROVIDER_SUCCESS`, DECLINED to `PROVIDER_DECLINE` (failure code = the vendor's code), NOT_PROCESSED to `PROVIDER_FAILURE` (failure code = the result code), UNKNOWN to `PROVIDER_TIMEOUT`, ACCEPTED_PENDING to no transition. The `ProviderCharge` (merchant reference = payment id) is built once and passed unchanged to the next candidate; each vendor keeps its own ledger.
- [FailoverRouting](../../src/main/java/com/senior/payplay/provider/routing/FailoverRouting.java) only supplies the order (hint first, otherwise `registry.supporting(method)` ascending by name); whether the core moves on is the core's decision. `ByMethodRouting` and `LowestFeeRouting` return one candidate, so the loop has no next element; `SwitchableRouting` delegates to the current `RoutingMode`, switchable at runtime in lab mode.
- The charge path holds no lock across any of this (ADR-011), so a slow first candidate delays only its own request.
- Worked examples:
  1. Provider down, failover on. ZenPay enabled, `--routing FAILOVER`, CardCo set to `DOWN` (`POST /lab/vendors/cardco/mode?mode=DOWN`): O1 with `tok_card_ok_001` and no hint: cardco throws before recording (NOT_PROCESSED `provider_down`), the core publishes `payment.failover` with the detail `cardco->zenpay after provider_down`, zenpay approves: 201 SUCCEEDED, `provider` `zenpay`, vendor charges cardco 0 and zenpay 1, the audit trail contains `payment.failover` (S05-04; PREDICTED). The `fee` field still shows the first candidate's fee (1998 for cardco), a documented simplification.
  2. Provider down, failover off. Same setup with `BY_METHOD`: one candidate, 201 FAILED with `failureCode` `provider_down`, vendor charges 0 (`withoutFailoverRoutingOnlyTheFirstProviderIsTried`).
  3. Timed out but charged. `tok_card_late_001` with `FAILOVER`: cardco records the charge and answers after 1500 ms, the guard gives up (UNKNOWN), the payment is UNKNOWN, NO failover happens, zenpay charges 0 (`anUnknownOutcomeNeverFailsOver`, S05-04). Reconciliation then finds the cardco charge (ADR-012).
  4. Declined. `tok_card_decline_001`: DECLINED with `insufficient_funds`, no failover (`aDeclineNeverFailsOver`).
  5. A hint. A request body with `"provider":"cardco"` while cardco is down: routed to cardco alone and FAILED, because a hint means "this provider only" (`aProviderHintRoutesToThatProviderAloneEvenWhenItIsDown`).

## Rejected alternatives and reasons

- B and G: both can double charge, B through an ambiguous outcome and G by construction.
- C: sound only with a vendor contract that guarantees status answers within the window; revisited in the migration trigger.
- D: depends on every vendor's deduplication; the wallet vendor in this project is the counter-example.
- E: a different tool for a different problem (stop calling a failing dependency); added in Week 12 on top of this rule.
- F: it is the default, not the whole product: failover is available when the operator chooses it.
- H: kept as the fallback for UNKNOWN.

## Consequences

### Positive

- Failover cannot create a second charge by itself: the only trigger is a vendor answer that means "nothing happened", and the contract tests force every adapter to classify a down vendor that way (`aDownVendorIsNotProcessedBecauseNothingHappened`) and a slow vendor the other way (`aVendorSlowerThanTheGuardIsUnknownWithinTheBoundAndNothingIsRecorded`, `theLateKeywordIsUnknownButTheVendorHoldsTheCharge`).
- The rule is one `if` in one method, easy to review and to prove with a scripted fake (`FailoverTest` runs against `FakeProvider`, no vendor class).
- The audit trail names the failover (`payment.failover`) with the codes involved.
- Declines are final: a retry on another provider is not a way to probe cards.

### Negative

- Sales are lost during partial outages: every ambiguous failure becomes UNKNOWN and blocks the order until reconciliation or the customer's patience resolves it (ADR-012).
- The `fee` of the view is the first candidate's and is not updated after a failover; `Payment.provider()` is the last tried, so a reader may see a fee that does not belong to the provider shown (documented simplification).
- Failover to an equivalent provider changes the fee and the settlement account silently from the shopper's point of view; a real gateway would need a business rule for that.
- Only cards can fail over here; the pattern is shown with one scenario, not with a full topology.
- The correctness of the rule depends on the adapter's classification. A real vendor adapter that maps a connection reset after the request was sent to NOT_PROCESSED would reintroduce double charges. Only failures that happen before any byte reaches the vendor (connection refused, DNS failure) are NOT_PROCESSED; everything after is UNKNOWN. The simulators do not model the mid-flight reset (item 2).
- There is no circuit breaker: with a down provider every request pays a fast failure first; with a slow provider every request pays the guard timeout (no bulkhead, item 8).

## Risks and failure modes

- Misclassification in a new adapter (see above). Mitigation: the 14 inherited contract tests run once per adapter (`CardCoAdapterContractTest`, `UpiNetAdapterContractTest`, `WalletlyAdapterContractTest`, `ZenPayAdapterContractTest`); a new adapter must extend `ProviderContractTest` and pass the down, slow, late and timeout cases.
- Wrong routing mode left on in production: `FAILOVER` is a configuration, visible in `GET /lab/config` and in the start-up log of `start.sh`; the default is `BY_METHOD`.
- An operator treats `payment.failover` as proof that the first provider was clean. It is proof that the first provider ANSWERED "nothing processed"; the vendor ledgers are the evidence, which is why S05-04 asserts vendor charges and not only gateway statuses.
- The rule says nothing about refunds: a refund that times out is not retried or failed over, it is 502 `provider_unavailable` and the client retries with the same key and refund reference (ADR-011; item 9).

## Operational burden

Low. Metrics per provider (`calls`, `approved`, `declined`, `notProcessed`, `unknown`) in `/lab/stats` show which providers fail how; `bus.byType.payment.failover` counts failovers. Switching the routing mode is a lab call or a restart.

## Reversibility

HIGH. The rule is local to `charge`; making failover available on UNKNOWN (Option C) or adding a breaker changes that method and the routing configuration, not the ports.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `FailoverTest` (7: `notProcessedFailsOverToTheNextCandidate`, `sentIsAppliedOnlyOnceEvenAfterAFailover`, `notProcessedOnTheLastCandidateFailsThePaymentWithThatCode`, `anUnknownOutcomeNeverFailsOver`, `aDeclineNeverFailsOver`, `withoutFailoverRoutingOnlyTheFirstProviderIsTried`, `aProviderHintRoutesToThatProviderAloneEvenWhenItIsDown`), `RoutingStrategiesTest` (14, among them `failoverListsEveryCapableProviderAscendingByName`, `byMethodPicksTheFirstCapableProviderByNameEvenWhenAnotherIsCheaper`, `aProviderHintWinsInEveryModeAndIsAlone`), `ProviderContractTest` (14 per adapter), `PaymentApiTest.aProviderHintRoutesToThatProvider`, `LabApiTest.theRoutingModeSwitchesAtRuntimeAndBadRequestsAreRejected`.
- Scenarios: S05-04 (BY_METHOD FAILED with vendor charges 0; FAILOVER SUCCEEDED on zenpay with cardco 0, zenpay 1 and `payment.failover` in the audit trail; `tok_card_late_001` with FAILOVER UNKNOWN, no failover, zenpay charges 0; a declined card never fails over; PREDICTED), S05-02 (routing modes at runtime), S05-05 (the UNKNOWN case in isolation).
- Not covered: no test of a vendor that fails after receiving the request without recording it, and none of a failover chain of three providers (only card has two).

## Migration trigger

Reconsider if: a real vendor contract guarantees idempotent status queries (then Option C: query the first provider before failing over on UNKNOWN); outages become frequent (add a circuit breaker and a bulkhead, Week 12, in front of the candidate loop); refunds need failover (they must go to the provider that charged, so no); the business needs fee-aware failover (update the stored fee when the provider changes); more than two providers serve one method (add weights and per-provider health).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-18 resilience controls and their order), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../13-QUESTIONS.md](../13-QUESTIONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 8](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md)
