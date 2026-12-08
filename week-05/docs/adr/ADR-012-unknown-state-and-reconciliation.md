# ADR-012: An explicit UNKNOWN state for ambiguous provider outcomes, resolved by reconciliation against the provider's own ledger

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The tests, scenarios and timings below are PREDICTED to pass, not run. Timing behaviour of `Future.cancel(true)` on a virtual-thread executor is UNVERIFIED (check C-05); timing tolerances are check C-13. Limits: 17 section 8 items 2, 4, 8, 9, 16 and 17 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-006](ADR-006-decorators-for-timeout-and-metrics.md), [ADR-007](ADR-007-state-pattern-for-payment-lifecycle.md), [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [ADR-013](ADR-013-failover-only-on-not-processed.md), [ADR-014](ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md), [ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md).

## Context

### Business context

The gateway asks CardCo to charge INR 999.00 and the call takes longer than the gateway is willing to wait. At that moment three different worlds are possible: the vendor never saw the request, the vendor declined it, or the vendor charged the shopper and the answer is still on the wire. The gateway cannot tell which. Whatever label it puts on the payment is a guess. If the label is FAILED and the shopper retries, a charged shopper pays twice. If the label is SUCCEEDED and the vendor never charged, the shop ships goods for free. The only honest label is "we do not know", and the only honest way out is to ask the vendor afterwards, using the reference the gateway sent with the charge.

The simulator makes all three worlds reproducible with fake tokens: `tok_card_error_001` (the vendor was unreachable: certainly nothing happened), `tok_card_timeout_001` (the vendor sleeps 5000 ms and never records a charge: ambiguous, truly nothing charged) and `tok_card_late_001` (the vendor RECORDS the approved charge immediately and answers after 1500 ms: ambiguous, truly charged).

### Functional requirements

- A provider call that exceeds `payplay.provider.timeout-ms` (default 800, range 1..10000) ends in outcome UNKNOWN, code `provider_timeout`, for `charge`, `refund` and `queryStatus` alike.
- A charge that ends UNKNOWN moves the payment CREATED -> PENDING -> UNKNOWN (trigger `PROVIDER_TIMEOUT`); the HTTP answer is 202 (not final) and the payment has no `failureCode`.
- UNKNOWN never fails over (ADR-013), never retries automatically, and blocks a new payment of the same order (409 `payment_in_progress`, ADR-011).
- UNKNOWN is left by exactly these events: a late provider answer or a signed webhook (`PROVIDER_SUCCESS`, `PROVIDER_DECLINE`, `PROVIDER_FAILURE`) or reconciliation (`RECONCILED_SUCCESS`, `RECONCILED_DECLINE`, `RECONCILED_FAILURE`). A second `PROVIDER_TIMEOUT` is rejected (the state already says "unknown").
- `POST /api/v1/admin/reconcile` examines every PENDING or UNKNOWN payment at least `payplay.reconcile.min-age-ms` old (default 0): `queryStatus(paymentId)`; APPROVED -> SUCCEEDED; DECLINED -> DECLINED with the vendor's code; NOT_PROCESSED (the vendor has no record) -> FAILED `not_found_at_provider`; ACCEPTED_PENDING or UNKNOWN -> unchanged and counted in `stillUnknown`. Each resolution publishes `reconcile.resolved`.
- The report also lists `ledgerMismatches`: one line `paymentId=PAY-000001 gateway=FAILED vendor=APPROVED` for every payment where the gateway and the vendor disagree on whether money moved. An empty list means the ledgers agree.

### Non-functional requirements

- Fail honest: a timeout must never be reported as a decline or a failure.
- Bounded wait: a request thread waits at most the guard timeout for a vendor (ADR-006); `waitMs` is the only other wait (ADR-014).
- Reconciliation is idempotent: running it twice resolves each payment once; a payment decided in between (by a webhook) is left alone.
- Authenticated: only the holder of the admin token may trigger it (ADR-016).

### Constraints

- No scheduler, no queue, no database (ADR-001): reconciliation runs only when called (item 4); there is no backoff and no alert.
- Every vendor offers a status lookup by merchant reference (`StatusPort`); the gateway uses the payment id as merchant reference for exactly this reason (ADR-009).
- Vendor simulators have invented APIs and no network (item 2): the real-world race "the vendor is still processing" is only modelled by the keyword behaviours.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Explicit UNKNOWN state plus on-demand reconciliation against the vendor ledger (chosen) | Yes | Honest, safe against double charge, auditable (`reconcile.resolved`, event history). Needs a trigger and an operator. |
| B. Treat a timeout as FAILED (the legacy engine) | Yes | Simplest. The customer retries and is charged twice when the vendor had processed the first call (`timeoutIsFailedAndTheCustomersRetryChargesAgain`). |
| C. Treat a timeout as PENDING (reuse the asynchronous state) | Yes | One state fewer. Conflates "the vendor accepted and will call back" with "the vendor may not even have received it"; webhooks are expected for PENDING, never for UNKNOWN. |
| D. Retry the charge automatically with the same reference | Yes | Safe only if every vendor dedupes by reference. Walletly does not; a blind retry of a charge is the dangerous act (ADR-013). |
| E. Query the vendor inline right after the timeout | Yes | Often sufficient, and the next call can also time out; it still needs UNKNOWN as the fallback, and it doubles the request's latency bound. |
| F. Background reconciler on a schedule with backoff and alerting | Yes | The production answer; needs a scheduler, state across restarts and an alert channel. Named as the migration target (item 4). |
| G. Rely on webhooks only | Yes | Cheap and useful (UPI), but a lost callback (`never001@payplay`) leaves PENDING forever; reconciliation is the safety net. |
| H. Manual resolution by support staff reading vendor dashboards | Yes | Works at tiny volume, no audit trail in the gateway, no ledger check. |

Selection criteria, in order: (1) never label a payment with an outcome that was not observed, (2) never cause a second charge, (3) a lost answer or a lost callback is recoverable, (4) every resolution is auditable, (5) testable with deterministic simulators.

## Decision

Option A.

- The bound lives in [TimeoutGuardProvider](../../src/main/java/com/senior/payplay/provider/decorator/TimeoutGuardProvider.java): it submits the call to the factory's virtual-thread executor, waits `timeoutMs`, and on `TimeoutException` calls `future.cancel(true)` (which interrupts the vendor's sleep) and returns `ProviderResult.unknown(PROVIDER_TIMEOUT, ...)`. A caller interrupt is restored and answers UNKNOWN `provider_interrupted`. A vendor "connection" failure is NOT turned into UNKNOWN by the guard: the adapter has already translated it to NOT_PROCESSED `provider_down` for a charge and to UNKNOWN `provider_down` for a status query (nothing may be concluded from a vendor that cannot answer). Any other exception becomes UNKNOWN `provider_error` in `AbstractProviderAdapter`.
- The outcome is applied in `PaymentService.applyOutcome`: `UNKNOWN -> transitions.tryApply(p, PaymentTrigger.PROVIDER_TIMEOUT, "no answer from <provider>", null)`. `tryApply` returns without effect when a webhook decided the payment meanwhile. [UnknownState](../../src/main/java/com/senior/payplay/domain/state/UnknownState.java) accepts the six resolving triggers and nothing else; `PaymentStatus.settled()` is false for UNKNOWN so `awaitSettled` does not return early (ADR-007).
- [Reconciler](../../src/main/java/com/senior/payplay/core/Reconciler.java) (package-private in `core`) iterates `store.all()` ascending by id, selects PENDING or UNKNOWN payments with `Duration.between(createdAt, now) >= minAgeMs`, asks the payment's own provider `queryStatus(p.id())` (a missing provider or any exception is reported as UNKNOWN, so nothing is concluded), maps the answer as in the requirements, and applies it through `Transitions.tryApply`, so a payment decided by a webhook between the read and the write is not overwritten. After the pass `ledgerMismatches()` asks the vendor again for every settled payment that has a provider: SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED versus a vendor answer other than APPROVED, and DECLINED or FAILED versus APPROVED, produce one line each.
- [AdminController](../../src/main/java/com/senior/payplay/api/AdminController.java) exposes `POST /api/v1/admin/reconcile` behind `X-Admin-Token` (503 `admin_disabled` without a configured token, 401 `unauthorized` otherwise; ADR-016).
- Worked examples (all with fake tokens; S05-05 starts the application with `--timeout-ms 300`):
  1. Charged but unknown. `tok_card_late_001` on O1: the vendor records the charge at once and answers after 1500 ms, the guard gives up at 300 ms, the payment is UNKNOWN (202), the vendor ledger shows 1 charge. A replay of the same key is 200 and still UNKNOWN; a new key for O1 is 409 `payment_in_progress`; `POST /api/v1/admin/reconcile` resolves the payment to SUCCEEDED (`reason` `vendor_approved`) and `ledgerMismatches` is empty. The customer is neither charged twice nor left with a lost payment.
  2. Never charged. `tok_card_timeout_001` on O2: the vendor sleeps and records nothing; the payment is UNKNOWN; reconciliation finds no record and sets FAILED `not_found_at_provider`; vendor charges 0 (`reconciliationResolvesToFailureWhenTheVendorHasNoRecord`). The shopper may now pay again (FAILED does not block, ADR-011).
  3. A lost callback. UPI `never001@payplay` is PENDING because the vendor recorded the success and never emitted the webhook; reconciliation asks `queryStatus`, gets APPROVED and moves PENDING to SUCCEEDED (`aLostCallbackIsResolvedByReconciliation`, S05-07).
  4. Ledger disagreement. Gateway FAILED while the vendor holds an approved charge gives `paymentId=PAY-000001 gateway=FAILED vendor=APPROVED` (`ledgerMismatchIsReportedWhenTheGatewayFailedButTheVendorCharged`).

## Rejected alternatives and reasons

- B: the exact failure the legacy engine demonstrates: FAILED plus a retry is a second charge.
- C: UNKNOWN and PENDING need different recovery (wait for a callback versus ask the vendor); a separate state keeps the table honest (PaymentStateTableTest proves the 19 accepted cells of 80).
- D, E: valid additions on top of A; neither removes the need for UNKNOWN.
- F, G, H: F is the migration target; G is covered as a first line (webhooks) with reconciliation as the net; H has no audit trail in the system.

## Consequences

### Positive

- No timeout is ever presented as a failure: `aTimeoutLeavesTheExplicitUnknownStateWithoutAFailureCode`, `anUnknownOutcomeNeverFailsOver`.
- A charged-but-unknown payment is recoverable and visible at the vendor ledger (`VendorSnapshot.charges` 1 for one payment).
- Resolution is auditable: the event history has an entry from UNKNOWN to SUCCEEDED with trigger `RECONCILED_SUCCESS` and detail `reconciliation: vendor_approved`, and the bus carries `reconcile.resolved`.
- Race-safe: `onlyPaymentsOldEnoughAreExamined`, `settledPaymentsAreNotExamined`, `aWebhookAfterReconciliationIsIgnoredAsAlreadyApplied`.

### Negative

- A payment can stay UNKNOWN for as long as nobody calls the endpoint (item 4): no schedule, no backoff, no alert; the order is blocked in the meantime.
- Reconciling NOT_PROCESSED as FAILED assumes "no record" means "never charged". With a real vendor that is still processing, an immediate reconcile could fail a payment that is about to be charged. `payplay.reconcile.min-age-ms` is the mitigation (set it above the vendor's longest processing time) and the default of 0 is a lab convenience; a production design would re-check before the final state or use the vendor's own "not found within the window" semantics.
- `ledgerMismatches` reports a SUCCEEDED payment as a mismatch whenever the vendor answers anything but APPROVED, including UNKNOWN from a DOWN or SLOW vendor, so a degraded vendor produces false lines (item 16). It also issues one guarded status query per settled payment, serially: with many payments and a slow vendor one reconcile call can run for a long time.
- A payment decided by a webhook between the status read and the resolve is counted in `stillUnknown` instead of `resolved` (item 17, cosmetic); a `provider_closed` answer of a shut-down guard executor would resolve a payment to FAILED `not_found_at_provider` (shutdown only).
- A refund whose provider call times out is reported as 502 `provider_unavailable` and not recorded, so a refund that did happen at the vendor is invisible until it is retried with the same refund reference (item 9).
- The guard has no bulkhead: abandoned vendor calls are cancelled by interrupt but not limited in number (item 8).

## Risks and failure modes

- The operator reconciles too early (min-age too small) against a slow real vendor: a false FAILED followed by a customer retry can double charge. The simulator cannot show this; it is a documented risk of the design (ASSUMPTION: real vendors may take longer than the gateway timeout to record a charge).
- The vendor's status query itself times out: the answer is UNKNOWN, the payment stays UNKNOWN, `stillUnknown` counts it; the next call tries again.
- Process restart: state is in memory (item 1), so UNKNOWN payments are forgotten with the rest; durable UNKNOWN records are the first thing a persistent version needs.
- A vendor that deduplicates by merchant reference must be asked with the same reference; the payment id is stable, so it is.
- `late` and `timeout` behaviours are keyed by fake instrument strings (item 2), which is how the lab forces the ambiguity; a real vendor offers no such switch.

## Operational burden

Medium. An operator (or a script) must call the endpoint; `/lab/stats` shows `payments.byStatus.UNKNOWN` and `PENDING`, `bus.byType` includes `reconcile.resolved`, and the provider metrics count `unknown`. A runbook entry and a schedule belong to the migration trigger.

## Reversibility

MEDIUM. The UNKNOWN status and the 202 answer are visible to clients; the trigger mechanism (manual endpoint) can be replaced by a scheduler without changing the state machine.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `ReconciliationTest` (11: `aTimeoutLeavesTheExplicitUnknownStateWithoutAFailureCode`, `reconciliationResolvesAnUnknownPaymentToSuccessWhenTheVendorCharged`, `reconciliationResolvesToFailureWhenTheVendorHasNoRecord`, `reconciliationResolvesToDeclineWhenTheVendorDeclined`, `anAmbiguousVendorAnswerLeavesThePaymentUnchangedAndCountsItStillUnknown`, `aLostCallbackIsResolvedByReconciliation`, `onlyPaymentsOldEnoughAreExamined`, `settledPaymentsAreNotExamined`, `ledgerMismatchIsReportedWhenTheGatewayFailedButTheVendorCharged`, `ledgerMismatchIsReportedWhenTheGatewaySucceededButTheVendorHasNoCharge`, `agreeingLedgersGiveAnEmptyMismatchList`), `TimeoutGuardProviderTest` (`aHangingChargeIsUnknownProviderTimeoutNearTheBound`, `theTimeoutInterruptsTheVendorThread`, `refundAndStatusQueryAreGuardedToo`, `aCallersInterruptIsRestoredAndAnswersUnknownInterrupted`), `ProviderContractTest` (`aVendorSlowerThanTheGuardIsUnknownWithinTheBoundAndNothingIsRecorded`, `theTimeoutKeywordIsUnknownAndRecordsNothing`, `theLateKeywordIsUnknownButTheVendorHoldsTheCharge`, `aDownVendorCannotAnswerAStatusQueryAndThatIsUnknownNotNoRecord`), `PaymentStateTableTest.unknownIsNotSettledAndTimeoutTwiceIsRejected`, `PaymentTest.timeoutPathPassesThroughUnknownAndIsResolvedByReconciliation`, `AdminApiTest` (`aMissingOrWrongTokenIs401`, `aProviderTimeoutIsResolvedByReconciliationAndTheLedgersAgree`, `aTimeoutWithoutAVendorChargeIsResolvedAsFailed`, `aLostCallbackIsResolvedByReconciliation`), `PaymentApiTest.aProviderTimeoutIsTheExplicitUnknownState`.
- The contrast: `LegacyPaymentProcessorTest.timeoutIsFailedAndTheCustomersRetryChargesAgain` (ADR-015).
- Scenarios: S05-05 (202 UNKNOWN within 2500 ms, vendor charges 1, replay 200, new key 409, reconcile gives SUCCEEDED and empty `ledgerMismatches`, `tok_card_timeout_001` on O2 becomes FAILED `not_found_at_provider` with vendor charges 0, reconcile without a token is 401; PREDICTED), S05-07 (`never001@payplay` PENDING until `reconcile`), S05-06 (the baseline charges twice for one timed-out order).
- Checks: C-05 (`Future.cancel(true)` interrupts the vendor sleep on a virtual thread), C-06 (the async simulator scheduler), C-13 (timing tolerances: timeout 300 ms gives UNKNOWN within 2500 ms).

## Migration trigger

Reconsider if: UNKNOWN payments are found only by customers calling support (add a scheduled reconciler with exponential backoff and an alert on age); a real vendor needs a longer decision window (make `min-age-ms` per provider and re-check before FAILED); volumes make serial status queries slow (batch or bounded concurrency; compute `ledgerMismatches` separately); state must survive restarts (persist UNKNOWN with its attempts); a bulkhead is required (limit concurrent guarded calls per provider, Week 12).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-18 resilience controls and their order, D-16 distributed workflow), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 4](../17-VERIFICATION.md), [item 8](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 16](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md)
