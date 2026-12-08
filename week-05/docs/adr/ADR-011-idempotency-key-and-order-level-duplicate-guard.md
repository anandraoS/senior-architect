# ADR-011: Idempotency-Key with a fingerprint and an atomic claim, plus an order-level duplicate guard under a per-order lock

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The unit, API and scenario evidence below is PREDICTED to pass, not run. The 20 and 32 thread concurrency tests depend on check C-08. Limits: 17 section 8 items 1, 7, 18 and 19 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [ADR-002](ADR-002-money-as-long-minor-units-inr-only.md), [ADR-012](ADR-012-unknown-state-and-reconciliation.md), [ADR-013](ADR-013-failover-only-on-not-processed.md), [ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md).

## Context

### Business context

A shopper double-clicks "Pay". A mobile client loses the response and retries. Two browser tabs pay the same order. Each of these arrives as several requests within milliseconds, and each request, if executed, moves real money. The business rule is simple: order O1 is paid once. The vendor-side count of charges is the only count that matters: a gateway that answers 409 but charged twice has failed.

There are two different duplicates, and they need two different guards:

1. The same request sent again (a retry): it must be answered again, never executed again. Tool: an idempotency key chosen by the client.
2. A different request for an order that is already paid or being paid (a second tab, a second device, a client that generated a new key): it must be refused. Tool: a guard on the order itself.

### Functional requirements

- Header `Idempotency-Key`, `^[A-Za-z0-9._-]{8,64}$` (400 `invalid_idempotency_key` otherwise), required on `POST /api/v1/payments` and on `POST /api/v1/payments/{id}/refunds`.
- Same key and same request: answered as a replay, HTTP 200 with `Idempotent-Replay: true`, the current state of the same payment; no second payment, no second provider call.
- Same key with a different request (different order, amount, currency, method, instrument or provider hint): 422 `idempotency_key_reused`.
- Concurrent duplicates: exactly one request creates the payment; the others wait (at most `payplay.idempotency.wait-ms`, default 3000) and answer as replays; 503 `request_in_progress` if the original takes longer.
- Errors are never stored: if the original failed before a payment existed (validation passed, but the order guard refused, or a bug), the same key may be tried again, and waiting duplicates are released with 409 `idempotency_abandoned`.
- Order guard, under a per-order lock: another payment of the order SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED gives 409 `order_already_paid`; another payment CREATED, PENDING or UNKNOWN gives 409 `payment_in_progress`; DECLINED and FAILED payments do not block a new attempt.
- Refund keys use the same registry in scope `refund`; a refund retry after a provider 502 must reuse the same refund reference so that a vendor that deduplicates by reference cannot refund twice.

### Non-functional requirements

- Atomic: the claim is one `putIfAbsent`; the guard and the creation of the payment are one critical section per order.
- No lock across a provider call on the charge path: a 5-second vendor call must not block unrelated orders, nor the same order's reads (17 section 8 item 18 records the one exception, the refund lock).
- Deterministic tests: a latch releases all threads together; counts are taken at the vendor (`VendorSnapshot.charges` against `uniqueMerchantRefs`).

### Constraints

- State is in memory (ADR-001): keys and fingerprints are forgotten at a restart (item 1), the registry has no expiry and no bound (item 7), and there is exactly one instance, so a JVM-local `ConcurrentHashMap` is a correct implementation of "atomic".
- Walletly is NOT idempotent at the vendor (a second `debit` with the same reference charges twice), so the gateway's own protection is the only protection for that provider (ADR-005).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Client `Idempotency-Key` + SHA-256 fingerprint + atomic claim with a future that duplicates wait on + order guard under a per-order lock (chosen) | Yes | Covers both duplicates, deterministic, testable with threads. Needs the "complete or abandon" discipline. |
| B. Idempotency key only, no order guard | Yes | A new key (second tab) still double-charges the order. |
| C. Order guard only, no key | Yes | A retry after a lost response gets 409 `payment_in_progress` or `order_already_paid` instead of the original payment: safe but unhelpful, and a declined-then-retried request cannot be told from a new attempt. |
| D. Dedupe by body hash only (no client key) | Yes | No client change; two honest purchases of the same cart within a window are swallowed, and the client cannot choose the scope of a retry. |
| E. Rely on the vendor's idempotency (merchantRef dedupe) | Yes | CardCo, UpiNet and ZenPay dedupe by reference, Walletly does not; the guard would exist for three providers out of four and the answer to the client would still be undefined. |
| F. Store the original response and replay it byte for byte | Yes | The classic payment API behaviour; needs response storage and a policy for a stale body (a replay of a PENDING answer after SUCCEEDED). The registry stores only the payment id, and the replay shows the CURRENT state, which is the more useful answer for a polling client. |
| G. Database unique constraint on `(key)` and a row lock on the order | Yes | The production answer (Week 03 pattern) and multi-instance safe; there is no database in this week (ADR-001). |
| H. One global lock around the whole pay method | Yes | Trivially correct and serialises every payment behind the slowest vendor call. |

Selection criteria, in order: (1) the vendor count of charges equals the number of distinct payments, (2) a retry is safe and answered, (3) a wrong key reuse is detected, (4) no lock is held across a provider call, (5) simple to verify with plain assertions.

## Decision

Option A.

- Order of checks in [PaymentService.pay](../../src/main/java/com/senior/payplay/core/PaymentService.java): key and `waitMs` format; validation without side effects (order exists, currency, amount range, amount equals order total, method, instrument grammar, provider hint, at least one routing candidate); then the claim. Nothing invalid ever claims a key, so a typo does not poison a key. The fingerprint is `RequestValidation.fingerprint(orderId, amount, currency, method, instrument, providerHint)`: SHA-256 of the parts joined with `|` (null counts as empty), lower-case hex.
- [IdempotencyRegistry](../../src/main/java/com/senior/payplay/idempotency/IdempotencyRegistry.java) (GRASP Pure Fabrication). The key is `(scope, key)` with scopes `pay` and `refund`, so the same string in two scopes is two independent claims. `claim` runs `entries.putIfAbsent(new Key(scope, key), mine)`: the first caller gets `fresh() == true`, later callers get `fresh() == false`, `fingerprintMatches()` and the original `CompletableFuture<String>`. The creator calls `complete(scope, key, resourceId)` or, when no resource exists, `abandon(scope, key)`; both are idempotent and synchronise on the entry, so "complete or abandon, exactly once" is atomic and `abandon` after `complete` keeps the entry. `abandon` removes the entry BEFORE releasing waiters (a retry after the release must find the slot free) and completes the future with 409 `idempotency_abandoned`. `awaitResourceId(timeoutMs)` throws 503 `request_in_progress` on timeout or interrupt (the interrupt flag is restored) and rethrows a fresh exception per waiter (a stored exception would carry a foreign stack trace). `clear()` releases all waiters as abandoned so a lab reset leaves no hanging thread.
- The claim is always settled: `pay` sets `settled = true` right after `idempotency.complete(...)` and its `finally` block calls `abandon` when `settled` is false. A failure inside charging is converted by `failInternally` (payment to FAILED `internal_error`) and the response is 500 `internal_error`; the claim is then abandoned because `complete` was never reached, so the key is free again. The order guard failure (409) takes the same path.
- Duplicates: `replayOfPayment` first checks the fingerprint (mismatch: 422 `idempotency_key_reused`, before any waiting), then `claim.awaitResourceId(idempotencyWaitMs)`, then returns `PayResult(view, created=false, replayed=true)`; the controller turns it into 200 with `Idempotent-Replay: true`. A duplicate that arrives while the original is waiting on a provider is therefore held for the provider call, bounded by the guard timeout (ADR-006) plus the registry wait.
- Order guard: `createUnderOrderGuard` runs `guardOrder(orderId)` and `new Payment(store.nextPaymentId(), ...)` inside `synchronized (store.orderLock(orderId))`. `guardOrder` scans `store.forOrder(orderId)`: any SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED payment throws `Errors.orderAlreadyPaid()`; otherwise any CREATED, PENDING or UNKNOWN payment throws `Errors.paymentInProgress()`. The lock is released before `charge(...)` runs, which happens outside every lock. Locks are per order (`PaymentStore.orderLock` uses `computeIfAbsent`), never global.
- Refund keys: `refund` claims scope `refund` with fingerprint `paymentId|amount|reason`; `PaymentStore.refundIdFor(key, fingerprint)` maps `key|fingerprint` to a refund id allocated only after the status and amount checks, so a retry after a 502 reuses the same `RFD-` id as `refundRef` and the vendor dedupes by it (vendors are idempotent by `refundRef`, brief 3.3).
- Worked examples:
  1. Retry after a lost response. Key `retry-key-0001`, O1, 99900, CARD `tok_card_ok_001`: first call 201 SUCCEEDED `PAY-000001`; the repeat is 200 with `Idempotent-Replay: true`, the same `paymentId`, vendor `charges` 1 (`sequentialReplayReturnsTheSamePaymentAndChargesOnce`, `sameKeyAndBodyIsAReplayWithOneCharge`).
  2. Wrong reuse. The same key with O2 and 250000 is 422 `idempotency_key_reused`, and nothing more is charged (`reusingAKeyWithAnotherRequestIsUnprocessableAndChargesNothingMore`, `sameKeyWithAnotherBodyIs422AndASecondPaymentOfAPaidOrderIs409`).
  3. Twenty concurrent identical requests. Exactly one is created (201, or 202 for UPI), 19 are 200 replays, `distinct_payment_ids` 1, vendor `charges` 1 (S05-03 through `bash scripts/tool.sh duplicates --base http://127.0.0.1:20501 --order O1 --count 20 --mode same-key`; PREDICTED).
  4. Twenty concurrent requests with different keys. Exactly one payment proceeds and succeeds; the others are 409 (`payment_in_progress` while the winner is PENDING, `order_already_paid` after it succeeded), vendor `charges` 1 (`concurrentRequestsWithDifferentKeysLetExactlyOnePaymentProceed`, S05-03; PREDICTED).
  5. Errors are not stored. A guard refusal (409) frees the key; once the order is no longer blocked the same key may be used (`errorsAreNotStoredSoTheSameKeyCanBeRetried`).

## Rejected alternatives and reasons

- B and C: each covers one of the two duplicates only; the scenario fires both kinds.
- D, E: wrong or incomplete; E is a mitigation, not a design, because Walletly is not idempotent.
- F: valid and common; the registry stores the id so the replay always shows the latest state, which fits a UPI payment whose first answer (202 PENDING) is outdated seconds later (`aReplayShowsTheCurrentStateOfThePayment`).
- G: the right production design, impossible here; it is the migration target.
- H: correct and unusable under any vendor latency.

## Consequences

### Positive

- One payment and one vendor charge for N identical requests, proven at the vendor ledger (`VendorSnapshot.charges` equal to `uniqueMerchantRefs`) and not only at the gateway.
- Two distinct failure answers for two distinct duplicates (422/200 for the key, 409 for the order), each with a stable error code.
- The order lock protects a few microseconds of in-memory work; a slow provider never blocks other orders (`theOrderLockIsNotHeldWhileTheProviderIsCalled`).
- A declined payment is a stored resource: replaying its key returns the DECLINED payment, and a genuine second attempt needs a new key, which the order guard allows because DECLINED does not block (`declinedAndFailedPaymentsDoNotBlockANewAttempt`).

### Negative

- The registry has no expiry and no size bound (item 7); a restart forgets every key (item 1), so a client retry after a restart is evaluated against the re-created fixture and may create a new payment; there is no multi-instance idempotency.
- A slow original request holds its duplicates' threads for up to the wait bound; ten thousand duplicates would hold ten thousand threads (`application.properties` does not enable virtual threads for the Tomcat request path; only the provider timeout guard uses a virtual-thread executor).
- `abandon` is a separate discipline: a creator that forgets the `finally` leaves duplicates waiting until 503. It is one `finally` in two methods (`pay`, `refund`) and is covered by `claimFutureIsCompletedByTheCreatorEvenWhenItFailsInAFinally`.
- The fingerprint includes the raw instrument inside a SHA-256 input kept in memory only; a low-entropy instrument could be brute-forced from a heap dump, which is accepted for fictional test tokens.
- `POST /lab/reset` and `PaymentService.reset()` are not atomic against in-flight requests (item 19).
- The refund lock is held across the provider refund call (item 18), so two refunds of one payment queue behind each other.

## Risks and failure modes

- A key with 8 characters from a weak generator collides across clients: the second client gets 422 or a replay of someone else's payment. The 8-character minimum and the fingerprint limit but do not remove this; keys should be random (UUID) and per client.
- Replay answers the current status, not the original: a client must read the `status` field, not assume 201 semantics.
- If the process dies between the vendor charge and `complete`, nothing remembers the charge: reconciliation (ADR-012) is the only way to find it, and only if the payment record survived, which it does not (item 1).
- Clock and ordering are not involved: no timestamp is used for the decision, so skew cannot cause a duplicate.

## Operational burden

Low. `/lab/stats` shows `idempotency.replays` and `idempotency.entries`; `requests.byStatus` shows 200 against 201 and 409; `POST /lab/reset` clears the registry.

## Reversibility

MEDIUM. The header name, the 200 replay with `Idempotent-Replay: true` and the 422/409 codes are part of the client contract; the in-memory registry behind them is internal and can become a unique constraint plus an outbox.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `IdempotencyRegistryTest` (13: `firstClaimIsFreshAndTheSecondIsADuplicateWithTheSameFingerprint`, `duplicateWithAnotherFingerprintIsFlaggedAndStillNotFresh`, `sameKeyInAnotherScopeIsAnIndependentClaim`, `awaitResourceIdTimesOutWith503RequestInProgress`, `abandonReleasesWaitersWith409AndFreesTheKey`, `abandonAfterCompleteKeepsTheEntry`, `thirtyTwoThreadClaimRaceGivesExactlyOneFreshClaim`, `clearEmptiesTheRegistryAndReleasesPendingWaiters` and five more), `IdempotencyTest` (8: `thirtyTwoConcurrentRequestsWithTheSameKeyChargeOnce`, `aDuplicateWaitsForTheOriginalAndAnswersAsReplay`, `aDuplicateGivesUpWith503WhenTheOriginalTakesTooLong`, `anInternalProviderErrorFailsThePaymentAnswers500AndFreesTheKey` and four more), `OrderGuardTest` (6: `aSucceededOrPartiallyOrFullyRefundedPaymentBlocksTheOrder`, `pendingUnknownAndCreatedPaymentsBlockWithPaymentInProgress`, `declinedAndFailedPaymentsDoNotBlockANewAttempt`, `ordersAreIndependentOfEachOther`, `concurrentRequestsWithDifferentKeysLetExactlyOnePaymentProceed`, `theOrderLockIsNotHeldWhileTheProviderIsCalled`), `PaymentApiTest` (`sameKeyAndBodyIsAReplayWithOneCharge`, `sameKeyWithAnotherBodyIs422AndASecondPaymentOfAPaidOrderIs409`), `RefundApiTest` (`partialThenFullRefundEndsInRefundedAndReplayChargesNothingTwice`, `sameRefundKeyWithAnotherAmountIs422`, `aVendorOutageIs502AndTheSameKeyMayBeRetriedAfterwards`), `InputHardeningTest.anInvalidIdempotencyKeyIs400`, `CliGatewayTest` (`duplicatesSameKeyIsClassifiedAndSendsOneKey`, `duplicatesDifferentKeysSendDistinctKeysAndCountConflicts`).
- The contrast: `LegacyPaymentProcessorTest.twentyRequestsWithTheSameKeyChargeTwentyTimes` and `concurrentDuplicatesAreAllChargedAndGetDistinctIds` show what the same traffic does without this ADR (ADR-015).
- Scenarios: S05-03 (20 concurrent same-key requests: 1 created, rest replays, vendor charges 1; 20 different keys: 1 payment, vendor charges 1; key reuse 422; sequential replay 200 with the header), S05-05 (a replay of an UNKNOWN payment is 200 and charges stay 1), S05-08 (a refund replay is 200 and the vendor refund total is unchanged), S05-06 (the same 20 requests on both engines).
- Checks: C-08 (the latch-released 20 and 32 thread tests are reliable on the Mac), C-19 (SHA-256 fingerprint determinism).

## Migration trigger

Reconsider if: payments must survive a restart or run on more than one instance (a unique constraint on `(scope, key)` with the fingerprint in the row, and a row lock or conditional update for the order guard; Week 03 pattern); key volume makes the unbounded map a memory risk (expiry window plus eviction); clients need the original response (store it, with a documented staleness rule); the vendors move to a real network (the key should also travel to the vendor as its own idempotency header).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 invariants under concurrent writers, D-18 resilience controls), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (pattern: idempotency key)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../13-QUESTIONS.md](../13-QUESTIONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 7](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 19](../17-VERIFICATION.md)
