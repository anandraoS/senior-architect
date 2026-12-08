# ADR-014: Signed, idempotent webhooks for asynchronous confirmation, and an optional bounded wait (`waitMs`) that gives a synchronous answer on top of it

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The tests, the scenarios and every timing below are PREDICTED, not measured. HMAC and constant-time comparison (C-04), the single scheduler thread of the UPI simulator (C-06), timing tolerances (C-13) and the lazy emitter without a bean cycle (C-17) are UNVERIFIED until run on the Mac. Limits: 17 section 8 items 2, 3, 11 and 23 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md), [ADR-007](ADR-007-state-pattern-for-payment-lifecycle.md), [ADR-008](ADR-008-observer-event-bus-with-failure-isolation.md), [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [ADR-012](ADR-012-unknown-state-and-reconciliation.md), [ADR-016](ADR-016-loopback-secrets-and-lab-endpoints.md).

## Context

### Business context

A shopper pays with UPI: the gateway asks UpiNet to collect INR 999.00, UpiNet answers "ACCEPTED" immediately, and the shopper approves on a phone. The result arrives seconds later (200 ms for `ok001@payplay` and `fail001@payplay`, 1500 ms for `slow001@payplay` in the simulator; real life is seconds to minutes) as a callback from the provider to the gateway. Two problems follow. First, the callback is an HTTP request from outside: anyone who can reach the endpoint could claim "payment PAY-000001 succeeded". Second, the shop's checkout page wants an answer, and a synchronous "Pay" button over an asynchronous provider has to choose between answering "still pending" and holding the connection open.

### Functional requirements

- UPI payments (`upinet`, asynchronous) answer 202 with status PENDING; the confirmation arrives at `POST /webhooks/{provider}` with `{"eventId","merchantRef","event"}`, `event` one of `payment.succeeded`, `payment.declined`, `payment.failed`.
- The callback must prove its origin: header `X-Provider-Signature` is the lower-case hex HMAC-SHA256 of the RAW body bytes with the webhook secret. Missing or wrong: 401 `webhook_signature_invalid`, nothing changes.
- Processing order: unknown or disabled provider 404 `unknown_provider`; signature; strict body (exactly the three string properties, `event` one of the three values, `eventId` and `merchantRef` matching their patterns, else 400 `invalid_webhook`); payment known (else 404 `payment_not_found`; the event id is NOT remembered); `eventId` already seen for this provider: 200 `duplicate`; payment's provider differs from the path: 200 `ignored` `provider_mismatch`; payment already in the target status: 200 `ignored` `already_applied`; the state does not accept the trigger: 200 `ignored` `illegal_transition`; otherwise apply and 200 `applied`.
- Authentic but not applicable events answer 2xx so that a real provider stops retrying; the audit event `webhook.ignored` records why nothing happened.
- `POST /api/v1/payments?waitMs=N` (0..5000, else 400 `invalid_wait`): when the payment is still PENDING after the charge, the request waits at most `waitMs` for the payment to settle and answers 201 with the final state, or 202 PENDING when the time ran out. `waitMs` is optional and defaults to 0 (answer at once).
- A lost callback (`never001@payplay`: the vendor recorded the success and never emitted it) must not leave the payment pending forever: reconciliation resolves it (ADR-012).

### Non-functional requirements

- The signature is computed over the bytes as sent: re-serialising parsed JSON would change them, so the controller must not parse before verifying.
- Constant-time comparison; no information about the matching prefix.
- Event handling is idempotent (the provider retries) and race-safe (two concurrent deliveries of one event id apply exactly once).
- Secrets: the webhook secret is at least 16 characters, generated per start into `.run/webhook-secret` (mode 600) and passed only through `PAYPLAY_WEBHOOK_SECRET` (ADR-016); it appears in no response, log or error text.
- The wait must be bounded and must not hold any lock.

### Constraints

- The "provider" is an in-process simulator (item 2): `UpiNetGateway` schedules the confirmation on a single scheduler thread and calls the `WebhookEmitter` interface; the implementation, `InProcessWebhookEmitter`, signs the body with the same secret and calls `PaymentFacade.webhook` directly, so the simulated callback travels the same verification code as an HTTP callback, minus the network hop and the body-size and media-type filters.
- One shared secret for all providers, no timestamp, event ids remembered in an unbounded in-memory set per provider (item 3).
- The request path runs on Tomcat platform threads; a waiting request occupies one (item 11 for the synchronous bus is the sibling concern).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Signed webhook (HMAC over raw body) + event-id dedupe + reconciliation as safety net + optional bounded `waitMs` (chosen) | Yes | Authenticated, idempotent, recoverable, and gives the checkout both modes. The wait is a deliberate, capped cost. |
| B. Client polling only (`GET /payments/{id}`), no `waitMs` | Yes | Cheapest for the server; every client writes a polling loop; the lab `timeline` command is exactly this loop. Fully valid and the right default for most clients (`waitMs` 0). |
| C. Block until settled with no bound (the legacy engine polls the vendor for up to 2500 ms) | Yes | Simplest client; unbounded or long thread occupation; `LegacyPaymentProcessor` shows the cost and still leaves PENDING forever after the poll (ADR-015). |
| D. Server push to the shopper (SSE or WebSocket) | Yes | Best experience; needs a connection registry, a push channel and reconnect semantics; out of scope this week. |
| E. Unsigned webhook protected by a secret URL | Yes | Easy; the secret is in URLs and logs and cannot be rotated per request. |
| F. Mutual TLS between provider and gateway | Yes | Strong transport identity; no certificates and no TLS in this lab (item 2); a production complement, not a substitute for per-message integrity. |
| G. Per-provider secrets, timestamp header and replay window (Stripe-style) | Yes | Stronger replay defence and blast-radius control; adds key management and a clock dependency. Named as the migration target (item 3). |
| H. Treat webhooks as hints and always confirm by `queryStatus` | Yes | Robust against forged or reordered events; costs one extra vendor call per event. A good production belt-and-braces option; here the signature plus state machine suffice. |
| I. Ignore the callback and rely on reconciliation only | Yes | Works; latency is "whenever someone reconciles". |

Selection criteria, in order: (1) an unauthenticated caller cannot change a payment, (2) a repeated or reordered event cannot corrupt the state, (3) a lost callback is recoverable, (4) the synchronous answer is available but bounded, (5) testable with a deterministic simulator and a fixed secret per JVM.

## Decision

Option A.

- Signing: [WebhookSigner](../../src/main/java/com/senior/payplay/core/WebhookSigner.java) wraps `javax.crypto.Mac` `HmacSHA256` (a new `Mac` per call, because instances are not thread safe), writes lower-case hex (`HexFormat`), and compares with `MessageDigest.isEqual` on the ASCII bytes of the expected and given signatures (constant-time for equal lengths; a wrong length is simply false). A blank secret is refused at construction; the start-up checks refuse a secret shorter than 16 characters without echoing it.
- Reception: [WebhookController](../../src/main/java/com/senior/payplay/api/WebhookController.java) requires the JSON media type, reads the raw bytes within the 4096-byte body limit (the `BodyLimitFilter` also answers 411 and 413 for `/webhooks/` before any signature work) and calls `PaymentFacade.webhook(provider, signature, rawBody)`. Lab counters are fed from the result (`applied`, `duplicate`, `ignored`) and from 400, 401 and 404 answers (`rejected`).
- Processing: [WebhookProcessor](../../src/main/java/com/senior/payplay/core/WebhookProcessor.java) implements the order above. Event ids live in `ConcurrentHashMap<String, Set<String>>` keyed by provider name; `Set.add` is atomic, so of two concurrent deliveries exactly one proceeds (`concurrentDeliveriesOfOneEventApplyExactlyOnce`). The event id is added only after the body was authenticated, parsed and the payment found, so a rejected or unknown-payment delivery does not burn the id (`anUnknownPaymentIsNotFoundAndItsEventIdIsNotRemembered`). The transition goes through `Transitions.apply`; an `IllegalTransitionException` raised by a race is re-read to choose between `already_applied` and `illegal_transition`. Failure codes for webhook-driven outcomes are `provider_declined` and `provider_failed`.
- Simulated provider side: `UpiNetGateway.collect` returns `ACCEPTED` at once; the confirmation is scheduled on the single scheduler thread (200 ms for `ok` and `fail`, 1500 ms for `slow`), recorded in the vendor ledger first and then emitted, outside the vendor's lock, so a receiver already finds a consistent ledger. `never` records and never emits. `InProcessWebhookEmitter` resolves the facade and the signer lazily through `ObjectProvider`, which breaks the start-up cycle `VendorSimulators -> emitter -> facade -> registry -> blueprints -> VendorSimulators`, and a failure in the emitter never kills the scheduler thread.
- Bounded wait: `PaymentService.awaitConfirmation(payment, waitMs)` runs after the idempotency claim was completed and only when `waitMs > 0` and the status is PENDING; it calls `Payment.awaitSettled(waitMs)`, a guarded `wait/notify` loop on the payment's own monitor (the monitor is released while waiting, `apply` calls `notifyAll()`), rounding a remaining time up to at least 1 ms because `wait(0)` means forever. The controller then answers 201 for a final state and 202 otherwise. No lock other than the payment's monitor is involved, and a duplicate request answers as a replay at once without waiting again (`aReplayDoesNotWaitAgain`).
- Worked examples (fake data, default `--lab` run; timings PREDICTED):
  1. Fast UPI, no wait. `ok001@payplay` for O1: 202 PENDING; about 200 ms later the in-process callback signs `{"eventId":"evt-1-PAY-000001","merchantRef":"PAY-000001","event":"payment.succeeded"}` and the payment becomes SUCCEEDED; `GET /api/v1/payments/PAY-000001` shows it (`upiPaymentIs202ThenConfirmedByTheAsynchronousWebhook`).
  2. The same payment with `waitMs=3000`: the request thread waits until the callback arrives (about 200 ms) and answers 201 SUCCEEDED (`upiWithWaitMsAnswers201WhenTheConfirmationArrivesInTime`, `waitMsTurnsAnAsynchronousConfirmationIntoASettledAnswer`).
  3. Slow UPI with a short wait. `slow001@payplay` with `waitMs=300`: the wait expires, the answer is 202 PENDING, and the payment becomes SUCCEEDED later (about 1500 ms after the call; `waitMsGivesUpAndReturnsPendingWhenNoConfirmationArrives`, S05-07).
  4. A forged callback. The same body with a wrong signature, produced by `bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-bad-0001 --bad-signature`: 401 `webhook_signature_invalid`, status unchanged, `webhooks.rejected` increments (`aMissingOrWrongSignatureIs401AndChangesNothing`). A correctly signed callback is produced with `--secret-file .run/webhook-secret` instead, so the secret is never on a command line.
  5. A late contradicting event. After SUCCEEDED, a validly signed `payment.failed` is 200 `ignored` `illegal_transition` and the status stays SUCCEEDED (`aLateFailureForASucceededPaymentIsIgnoredAsIllegalTransition`, `aLateContradictingEventIsIgnoredAndTheStatusStays`, S05-09).
  6. A redelivery. The same signed event id again is 200 `duplicate` and the state machine is not touched (`aDuplicateEventIdIsAnsweredAndNotAppliedTwice`); event ids are per provider (`eventIdsAreRememberedPerProvider`).

## Rejected alternatives and reasons

- B is not rejected as a client choice: `waitMs=0` is polling. It is not the only mode because the exercise needs a visible cost comparison between "answer now" and "hold the thread" (S05-07 reports the three elapsed times and does not assert them).
- C: unbounded holding; the legacy engine's blocking poll is the demonstration of why not.
- D: a different product feature.
- E, F: E leaks the secret; F is transport only and not available in the lab; both leave per-message integrity open.
- G, H: stronger and recommended for production; deferred by the migration trigger.
- I: leaves latency to chance; kept as the safety net, not the primary path.

## Consequences

### Positive

- An unauthenticated caller cannot change a payment: 401 before any parsing (`aBadOrMissingSignatureIsRejectedAndChangesNothing`), constant-time comparison, and a signature that depends on the exact bytes.
- Duplicates and reordering are harmless: event-id dedupe, `already_applied`, and the state machine refusing illegal transitions with a 2xx for the provider and an audit entry for the operator (`aSecondConfirmationIsIgnoredAsAlreadyApplied`, `aWebhookFromAnotherProviderIsIgnoredWithProviderMismatch`).
- One code path for the simulated and the HTTP callback: a bug found in the lab is a bug in the real path.
- The checkout can choose: `waitMs=0` for a fast answer and polling, a small `waitMs` for a mostly synchronous feel; the cap keeps the cost bounded.
- Receipts stay at one per payment even when SUCCEEDED arrives by webhook, reconciliation or a duplicate event (`ObserverAndResetTest.exactlyOneReceiptIsIssuedEvenWhenDuplicateAndRepeatedConfirmationsArrive`).

### Negative

- `waitMs` holds a Tomcat request thread for up to 5 seconds; many such requests exhaust the pool (the synchronous-façade-over-asynchronous-provider cost the lab makes visible). There is no admission control on these waits (a Week 02 and 04 topic).
- One shared secret for all providers, no timestamp and no replay window: a captured valid body stays valid for as long as the secret does, and the only replay defence is the remembered event id, whose set is unbounded and forgotten by a restart or a lab reset (item 3). In this lab the per-start secret limits the damage (a body captured before a restart no longer verifies afterwards), which is a property of the lab, not of the design.
- Unknown provider is answered 404 before the signature check, so an unauthenticated caller can learn which providers are enabled (the provider list is already public at `GET /api/v1/providers`; accepted).
- Answering 2xx for "authentic but ignored" hides conflicting provider events from provider-side dashboards; only the `webhook.ignored` audit event and the `webhooks.ignored` counter show them.
- The in-process callback skips the body-size and media-type filters and the network, so those protections are exercised only by `WebhookApiTest` and the S05-12 cases, not by every simulated confirmation.
- Under `payplay.engine=legacy` the in-process confirmations still call `facade.webhook`, which answers 404 `not_found` and increments `webhooks.rejected` (item 23, cosmetic; lab only).
- The synchronous event bus runs listeners on the thread that applies the webhook, so a slow listener delays both the webhook response and a waiting payer (item 11).

## Risks and failure modes

- Secret leakage through logs or error texts: `PayPlayProperties.toString` masks both secrets, error messages name properties not values, `StartupChecksTest.aBlankOrShortWebhookSecretIsRefusedWithoutEchoingIt` and S05-12 (grep of `.run/logs/app.log` for the secret value, never printed) look for it; the secret is visible to the same OS user through `ps eww` and `.run/` mode 600 (item 14).
- A signature computed over a parsed and re-serialised body would never match: the controller passes raw bytes on purpose.
- A callback that overtakes the answer of the charge call: `PaymentService.charge` applies `SENT` (PENDING) before it calls the provider, so a fast callback finds a payment that accepts it, and `applyOutcome` makes no transition for `ACCEPTED_PENDING`, so a payment already decided by that callback is not touched when the late answer is processed (the other outcomes use `tryApply` for the same reason). With a real provider the same ordering must be preserved.
- An `ACCEPTED_PENDING` payment whose callback never arrives stays PENDING and blocks the order (ADR-011) until reconciliation (ADR-012).
- Expected timings can differ on the Mac (C-13): `slow001@payplay` is PREDICTED to settle about 1500 ms after the call; S05-07 asserts at least 1000 ms of wall clock between the call and the end of the timeline, measured by the scenario and not by the tool's own timer.

## Operational burden

Medium. Operators watch `webhooks.applied`, `duplicate`, `ignored` and `rejected` in `/lab/stats` (a rising `rejected` means forged or misconfigured callers), the number of PENDING payments, and the request thread count while `waitMs` is in use (`requests.inFlight`, `maxInFlight`). The secret is regenerated at every start.

## Reversibility

MEDIUM. The webhook contract (header name, body fields, result values) and `waitMs` are client-visible; secrets, dedupe storage and the wait mechanism are internal and can be replaced (per-provider secrets, timestamps, a durable event store) without changing the state machine.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `WebhookSignerTest` (6: reference HMAC, lower-case hex, tampered body, tampered signature, other lengths, different secrets and a blank secret refused), `WebhookTest` (12, including `anUnknownProviderIsNotFoundBeforeAnySignatureCheck`, `malformedOrUnexpectedBodiesAreInvalidWebhook`, `aWebhookAfterReconciliationIsIgnoredAsAlreadyApplied`, `concurrentDeliveriesOfOneEventApplyExactlyOnce`), `AsyncConfirmationTest` (6: `anAcceptedPendingPaymentIsDecidedByTheWebhook`, `waitMsAlsoReturnsADeclineThatArrivesInTime`, `waitMsIsIgnoredWhenTheProviderAnswersSynchronously`, and the three named above), `WebhookApiTest` (8, including `theMediaTypeMustBeJson` and `theLabStatisticsCountWebhookOutcomes`), `PaymentTest` (`awaitSettledIsWokenByAnotherThreadApplyingTheOutcome`, `awaitSettledTimesOutWhilePendingAndWhileUnknown`, `awaitSettledPropagatesInterruption`), `UpiNetGatewayTest`, `CliGatewayTest` (`webhookIsSignedWithTheFirstLineOfTheSecretFile`, `webhookBadSignatureSendsADifferentWellFormedSignatureAndReportsTheRejection`).
- Contrast: `LegacyPaymentProcessorTest` (`upiBlockingPollSucceedsWithinItsBoundForAFastConfirmation`, `upiSlowConfirmationStillFitsTheBoundButBlocksForAboutASecondAndAHalf`, `webhookIsNotSupportedAndAnswersNotFound`), ADR-015.
- Scenarios: S05-07 (card sync 201 immediately; UPI `slow001@payplay` without wait 202 then SUCCEEDED with at least 1000 ms wall clock; `waitMs=3000` 201; `waitMs=300` 202 then SUCCEEDED; `never001@payplay` PENDING until reconcile; `fail001@payplay` DECLINED; elapsed times REPORT ONLY), S05-09 (events history, duplicate, late failed ignored, bad signature 401, provider mismatch ignored, unknown provider 404), S05-12 (bad webhook signature case; the secret never in a body or in the log), S05-10 (one receipt after a duplicate webhook).
- Checks: C-04 (HmacSHA256 and `MessageDigest.isEqual`), C-06 (single scheduler thread orders confirmations and stops at shutdown), C-07 (JDK `HttpClient` sends `Content-Length`; used by the lab `webhook` command), C-13 (timing tolerances), C-17 (lazy emitter, no bean cycle).

## Migration trigger

Reconsider if: a real provider is integrated (per-provider secrets with rotation, a timestamp header, a replay window and bounded dedupe storage; possibly a confirming `queryStatus` per event, Option H); `waitMs` is used on a busy path (move to polling, push or a queue with bounded admission); event volume grows (a durable, expiring event-id store); the callback must cross a network (TLS, or mutual TLS, in front of the endpoint); ordering matters (add event sequence numbers).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-18 resilience controls, D-19 admission model, D-07 threading model for request handling), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md) (API gateway and secrets entries)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../12-SECURITY.md](../12-SECURITY.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 3](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md)
