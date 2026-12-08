# 13 - Questions and answers

Status: GENERATED / NOT EXECUTED. These are study and interview questions with model answers, written from the design and the code of PayPlay (a fictional payment gateway: providers CardCo, UpiNet, Walletly and ZenPay are simulated inside the application, all data is invented). Nothing was compiled or run, so every figure in an answer is PREDICTED, ILLUSTRATIVE, ESTIMATE or ASSUMPTION, and a sentence like "the test proves" means "the test, once run, is written to prove". Behaviour that depends on Spring Boot 4, Spring 7, Tomcat 11, Jackson 3 or the JDK is UNVERIFIED until the checks of [17-VERIFICATION.md](17-VERIFICATION.md) have run (verify on the Mac). No answer claims that one pattern, thread model or design is better in general: the honest interview answer is always "it depends on the failure it must survive, and here is how I would check". Known defects are cited as "17 section 8 item N".

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [adr/ADR-003-strategy-for-methods-routing-and-fees.md](adr/ADR-003-strategy-for-methods-routing-and-fees.md), [adr/ADR-007-state-pattern-for-payment-lifecycle.md](adr/ADR-007-state-pattern-for-payment-lifecycle.md), [adr/ADR-010-dependency-inversion-ports-and-architecture-test.md](adr/ADR-010-dependency-inversion-ports-and-architecture-test.md), [adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [adr/ADR-012-unknown-state-and-reconciliation.md](adr/ADR-012-unknown-state-and-reconciliation.md), [adr/ADR-013-failover-only-on-not-processed.md](adr/ADR-013-failover-only-on-not-processed.md), [adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md](adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md), [adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md).

## 1. How to use this document

There are 62 questions in four tiers: B (basic: explain it to a new colleague), I (intermediate: choose and justify, read the code), A (advanced: analyse a race, a failure or a trade-off), ST (staff: design beyond this lab, defend a decision, lead the discussion). Each tier has worked examples with numbers (section after the questions of that tier). Each answer has: a kid-friendly analogy (to make the idea stick, never as the technical answer), the model answer, a follow-up or trap an interviewer may use, and the evidence in this repository (a real class, a test, a scenario, an ADR or a document). Topic families: PAT (design patterns), SOL (SOLID and GRASP), PAY (payments reliability), CON (concurrency), API (API design); every tier has several questions of every family.

Cover the answer with your hand, say it aloud in two minutes, then compare. Rules for good answers: state numbers only with a label; separate what a pattern guarantees from what this implementation does; say which failure the design survives and which it does not (the defect list is the honest part); say what you would measure before deciding and what would make you wrong. Class names are under `com.senior.payplay`; scenario IDs S05-01 to S05-12 are in [09-SCENARIOS.md](09-SCENARIOS.md).

## 2. Index

| Q | Topic | Family | Tier | Evidence |
|---|---|---|---|---|
| Q-01 | Strategy: methods, routing, fees | PAT | B | `MethodHandler`, `RoutingStrategy`, `FeePolicy`, S05-02 |
| Q-02 | Factory and registry | PAT | B | `ProviderFactory`, `ProviderRegistry`, S05-01 |
| Q-03 | Adapter: why every vendor looks different | PAT | B | `CardCoAdapter`, `ProviderContractTest` |
| Q-04 | Decorator: guard and metrics | PAT | B | `TimeoutGuardProvider`, `MeteredProvider` |
| Q-05 | Observer: listeners never break a payment | PAT | B | `PaymentEventBus`, S05-10 |
| Q-06 | State: a payment is a small machine | PAT | B | `PaymentStates`, `PaymentStateTableTest` |
| Q-07 | Single Responsibility, in plain words | SOL | B | `PaymentService`, `WebhookSigner`, `Reconciler` |
| Q-08 | Dependency Inversion, in plain words | SOL | B | `ChargePort`, `ArchitectureRulesTest` |
| Q-09 | What an idempotency key is | PAY | B | `IdempotencyRegistry`, S05-03 |
| Q-10 | Why money is a `long` | PAY | B | ADR-002, `PercentFee` |
| Q-11 | What UNKNOWN means | PAY | B | `UnknownState`, S05-05 |
| Q-12 | What a webhook is and why it is signed | PAY | B | `WebhookSigner`, S05-09 |
| Q-13 | Why a duplicate waits | CON | B | `Claim.awaitResourceId` |
| Q-14 | What the timeout guard does to the call | CON | B | `TimeoutGuardProvider.guarded` |
| Q-15 | 201, 202 and 200 | API | B | `PaymentController`, `PaymentApiTest` |
| Q-16 | The error body | API | B | `ApiExceptionHandler`, `ErrorBody` |
| Q-17 | Template Method versus Strategy | PAT | I | `AbstractProviderAdapter` |
| Q-18 | Builder for immutable requests | PAT | I | `PaymentRequest`, `ProviderCharge` |
| Q-19 | Where the state table lives | PAT | I | `AbstractPaymentState.targetOf`, `PaymentTest` |
| Q-20 | Decorator order matters | PAT | I | `ProviderFactory.build`, `MeteredProviderTest` |
| Q-21 | Open/Closed: add ZenPay | SOL | I | `ZenPayBlueprint`, S05-01 |
| Q-22 | Liskov and the contract tests | SOL | I | `ProviderContractTest`, item 21 |
| Q-23 | Interface Segregation: three ports | SOL | I | `ChargePort`, `RefundPort`, `StatusPort` |
| Q-24 | GRASP mapped to classes | SOL | I | `PatternCatalog`, S05-11 |
| Q-25 | Failover only on NOT_PROCESSED | PAY | I | ADR-013, `FailoverTest` |
| Q-26 | Idempotency key and order guard: why both | PAY | I | `OrderGuardTest`, S05-03 |
| Q-27 | How reconciliation resolves each answer | PAY | I | `Reconciler`, `ReconciliationTest` |
| Q-28 | What a client does with 202 UNKNOWN | PAY | I | S05-05, `AdminApiTest` |
| Q-29 | Webhook checks in order, and why 2xx for ignored | PAY | I | `WebhookProcessor`, `WebhookTest` |
| Q-30 | The lock structure | CON | I | `PaymentStore`, `PaymentService.pay` |
| Q-31 | How `waitMs` works and what it costs | CON | I | `Payment.awaitSettled`, S05-07 |
| Q-32 | "Total last" counters | CON | I | `PaymentEventBus`, `ProviderMetrics` |
| Q-33 | Strict reader or tolerant reader | API | I | `BodyReader`, `InputHardeningTest` |
| Q-34 | Body limit before the token check | API | I | `BodyLimitFilter`, S05-12 |
| Q-35 | When NOT to use these patterns | PAT | A | item 13, ADR-003 to ADR-010 |
| Q-36 | The cost of a change: baseline versus refactor | PAT | A | `ChangeCostCommand`, S05-06 |
| Q-37 | Observer, outbox and a synchronous bus | PAT | A | item 11, ADR-008 |
| Q-38 | State classes, enum switch or table data | PAT | A | `PaymentStateTableTest` |
| Q-39 | Enforcing DIP with a plain JUnit test | SOL | A | `ArchitectureRulesTest`, item 25 |
| Q-40 | Where SRP and DIP are still fuzzy | SOL | A | `PaymentService`, `ServiceBeans` |
| Q-41 | A refund that times out | PAY | A | items 9 and 18, `RefundTest` |
| Q-42 | Designing the reconciliation job | PAY | A | item 4, `payplay.reconcile.min-age-ms` |
| Q-43 | Exactly-once effect | PAY | A | `IdempotencyRegistryTest`, ADR-011 |
| Q-44 | Webhook security beyond the HMAC | PAY | A | item 3, [12-SECURITY.md](12-SECURITY.md) |
| Q-45 | Race analysis: two threads, one key | CON | A | `IdempotencyRegistry.claim`, `abandon` |
| Q-46 | Virtual threads in the guard | CON | A | item 8, [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| Q-47 | One scheduler thread and a synchronous bus | CON | A | `UpiNetGateway.confirm`, C-06 |
| Q-48 | Blocking poll versus `waitMs` versus polling | CON | A | `LegacyPaymentProcessor`, S05-07 |
| Q-49 | Designing an idempotency API | API | A | ADR-011, `PaymentController` |
| Q-50 | Evolving the payment API | API | A | `BodyReader`, `PaymentStatus` |
| Q-51 | The production payment store | PAY | ST | ADR-001, ADR-011 |
| Q-52 | Multi-provider routing at scale | PAY | ST | `SwitchableRouting`, ADR-003, ADR-013 |
| Q-53 | Reconciliation with settlement files | PAY | ST | `Reconciler.ledgerMismatches`, item 16 |
| Q-54 | Idempotency and the order guard across instances | CON | ST | `IdempotencyRegistry`, `PaymentStore.orderLock` |
| Q-55 | Bulkheads, breakers and UNKNOWN | CON | ST | [11-PERFORMANCE.md](11-PERFORMANCE.md) section 8 |
| Q-56 | Strangling the coupled baseline safely | PAT | ST | `PaymentFacade`, `LegacyParityTest`, ADR-015 |
| Q-57 | Defending the pattern density | SOL | ST | item 13, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) |
| Q-58 | A public payments API contract | API | ST | [12-SECURITY.md](12-SECURITY.md) 4.7 and 12 |
| Q-59 | Compliance posture: scope, tokens, keys | PAY | ST | [12-SECURITY.md](12-SECURITY.md) section 12 |
| Q-60 | Observability and SLOs | CON | ST | `ServiceStats`, [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| Q-61 | A provider outage, minute by minute | PAY | ST | S05-04, S05-05, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |
| Q-62 | Speaking about results you have not measured | API | ST | [17-VERIFICATION.md](17-VERIFICATION.md) |

## Part B - Basic questions

### Q-01 Strategy: what is it, and where is it in PayPlay?

Analogy: a toolbox with one slot for "the thing that tightens". You can put a screwdriver, a wrench or a drill in the slot; the person using the slot does not care which one, as long as it fits.

Answer: Strategy puts one decision behind an interface so that you can swap the implementation without touching the caller. PayPlay has three of them: the payment method (`MethodHandler` with `CardHandler`, `UpiHandler`, `WalletHandler`, each knowing its own instrument grammar and mask), the routing (`RoutingStrategy` with `ByMethodRouting`, `FailoverRouting`, `LowestFeeRouting`, switchable at run time through `SwitchableRouting`), and the fee (`FeePolicy` with `PercentFee(200)` for CardCo, `FlatFee(1000)` for ZenPay). `PaymentService` calls `routing.route(...)` and `feeFor(amount)` and never asks "which provider is this".

Follow-up and trap: "Is a `switch` on the method not simpler?" It is, until the third method and the fourth place that switches on it; the legacy engine shows the `if (method.equals("CARD")) ... else if` ladder with the same decision repeated in several places. Trap: calling any interface "Strategy"; the pattern is about interchangeable algorithms chosen by configuration or context.

Evidence: `RoutingStrategiesTest` (14), `MethodHandlersTest` (6), `FeePolicyTest`, scenario S05-02, ADR-003.

### Q-02 What are the Factory and the registry for?

Analogy: a school canteen. The kitchen (factory) prepares every dish the same way (a tray with a lid and a timer); the menu board (registry) tells you which dishes are on today.

Answer: `ProviderFactory` builds every enabled provider from `ProviderBlueprint` beans found by component scan (`CardCoBlueprint`, `UpiNetBlueprint`, `WalletlyBlueprint`, `ZenPayBlueprint`) and wraps each one as `MeteredProvider(TimeoutGuardProvider(adapter))`. It knows only the blueprint interface, never a concrete adapter, so adding a provider is adding a class. `ProviderRegistry` holds the built providers, ascending by name, and answers `find(name)` and `supporting(method)`. `GET /api/v1/providers` makes the registry visible: the default list has three names and `zenpay` only appears when it is listed in `payplay.providers.enabled`.

Follow-up and trap: "Why a blueprint and not `new CardCoAdapter()` in the factory?" Because then the factory changes for every provider (Open/Closed). Trap: a factory that grows an `if` per provider is a switch with extra steps.

Evidence: `ProviderFactoryTest` (9), `ExtensibilityTest` (a test-only blueprint is discovered by the unchanged factory), scenario S05-01, ADR-004.

### Q-03 What is an Adapter, and why does each simulated vendor look different?

Analogy: travel plugs. Every country has a different socket; the adapter in your bag lets your charger work in all of them without changing the charger.

Answer: the gateway speaks one language (`PaymentProvider`: `charge`, `refund`, `queryStatus`, answering `ProviderResult` with the outcomes APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN). Each vendor has its own: CardCo answers two-character codes (`00`, `51`), UpiNet answers the strings `ACCEPTED`, `PENDING`, `SUCCESS`, `FAILED`, Walletly throws its own exceptions, ZenPay returns result objects. An adapter (`CardCoAdapter`, `UpiNetAdapter`, `WalletlyAdapter`, `ZenPayAdapter`) translates both ways, so the vendor's shapes never leave the adapter. The vendors differ on purpose: that is the situation that makes the pattern necessary.

Follow-up and trap: "Where is the translation of 'the vendor is down'?" In the shared base class: a vendor's own connection exception becomes NOT_PROCESSED (query: UNKNOWN), anything else UNKNOWN `provider_error`. Trap: leaking a vendor type into the core ("it is only one field"); `ArchitectureRulesTest` forbids `core` from importing `provider.vendor`.

Evidence: `ProviderContractTest` (the same 14 tests run against each adapter), `CardCoAdapter.translate`, ADR-005.

### Q-04 What do the two decorators do?

Analogy: putting a phone in a case and then a pop-socket on the case. The phone (adapter) is unchanged; each layer adds one job and you can still hold it like a phone.

Answer: both implement `PaymentProvider` and wrap another `PaymentProvider`. `TimeoutGuardProvider` runs the call on a virtual thread and waits at most `payplay.provider.timeout-ms` (800 ms by default); on timeout it cancels the future with an interrupt and answers UNKNOWN `provider_timeout`. `MeteredProvider` counts every call and its outcome in `ProviderMetrics`. The order is `MeteredProvider(TimeoutGuardProvider(adapter))`, built in `ProviderFactory.build`. The core does not know either exists.

Follow-up and trap: "Why is the timeout not inside each adapter?" One place, one behaviour, and the adapter stays a translation. Trap: thinking the guard makes the provider faster; it only bounds how long the gateway waits.

Evidence: `TimeoutGuardProviderTest` (7), `MeteredProviderTest` (4), ADR-006.

### Q-05 What is the Observer here, and why does a failing listener not break the payment?

Analogy: a class bulletin board. The teacher pins one notice; whoever is interested reads it. If one pupil tears their copy, the notice and the other pupils are fine.

Answer: `PaymentEventBus` delivers each `PaymentDomainEvent` (`payment.created`, `payment.state_changed`, `payment.failover`, `refund.completed`, `webhook.applied`, and so on) to every subscribed `PaymentListener` in subscription order: `AuditTrailListener` (history per payment), `ReceiptListener` (one receipt `RCT-000001` per payment on the first transition to SUCCEEDED), `CounterListener`, `FaultyListener` (lab: throws on every event while enabled). A listener exception is caught, counted in `listenerFailures` and skipped, so the payment and the other listeners continue.

Follow-up and trap: "So listeners are free?" No: delivery is synchronous on the publisher's thread, so a SLOW listener slows the payment (17 section 8 item 11). Isolation covers exceptions only.

Evidence: `PaymentEventBusTest` (8), `ListenersTest` (11), scenario S05-10, ADR-008.

### Q-06 Why is a payment a "state machine"?

Analogy: a board game piece. It can only move along the drawn arrows; you cannot jump from START to FINISH.

Answer: a `Payment` has a status (CREATED, PENDING, SUCCEEDED, DECLINED, FAILED, UNKNOWN, PARTIALLY_REFUNDED, REFUNDED) and changes it only by applying a trigger (`SENT`, `PROVIDER_SUCCESS`, `PROVIDER_TIMEOUT`, `RECONCILED_SUCCESS`, `REFUND_PARTIAL`, ...). Each status is a class (`CreatedState`, `PendingState`, ...) that knows which triggers it accepts; anything else throws `IllegalTransitionException` (409). Of the 80 combinations of 8 states and 10 triggers, 19 are accepted; DECLINED, FAILED and REFUNDED accept nothing.

Follow-up and trap: "Why not an enum and a switch?" See Q-38. Trap: forgetting that UNKNOWN is a real state, not "pending with a note".

Evidence: `PaymentStateTableTest` (9: all 80 cells), `PaymentTest` (12), scenario S05-09, ADR-007.

### Q-07 What does the Single Responsibility Principle mean for `PaymentService`?

Analogy: in a kitchen the cook cooks, the cashier takes money, the cleaner cleans. If the cook also does the accounting, a mistake in either spoils both.

Answer: a class should have one reason to change. `PaymentService` owns the ORDER of the steps of a payment (validate, claim the key, guard the order, create, charge, complete). Everything else lives in a collaborator: `RequestValidation` (formats and limits), `WebhookProcessor` and `WebhookSigner` (callbacks), `Reconciler` (resolving unknown outcomes), `Transitions` (applying triggers and announcing them), `PaymentStore` (storage and locks), `IdempotencyRegistry` (keys), `MethodHandlers` (instrument rules). A change in the webhook rules touches `WebhookProcessor`, not the charge path.

Follow-up and trap: "Is `PaymentService` small, then?" About 435 lines is still a lot (see Q-40). Trap: reading SRP as "one method per class".

Evidence: `PaymentService` imports, `ArchitectureRulesTest`, [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md).

### Q-08 What is Dependency Inversion, and who checks it?

Analogy: a lamp and a wall socket. The lamp does not know which power station feeds the wall; both agree on the plug shape. Neither is hard-wired to the other.

Answer: high-level code (the core, which knows the payment steps) and low-level code (vendors) both depend on an abstraction (the ports `ChargePort`, `RefundPort`, `StatusPort`, `PaymentProvider`, and `WebhookEmitter`), owned by the high level. `core` imports only the domain, the ports, the registry, a routing Strategy and the observer; it never imports `provider.vendor`, `legacy`, `api`, `config` or `lab`. `ArchitectureRulesTest` is a plain JUnit test that reads the source text and fails when an import breaks these rules.

Follow-up and trap: "Does Spring's dependency injection equal dependency inversion?" No: injection is a mechanism; inversion is who owns the interface. Trap: an interface that mirrors one vendor's API is not an inversion.

Evidence: `ArchitectureRulesTest` (7), ADR-010, scenario S05-11.

### Q-09 What is an idempotency key, and why does a payment API need one?

Analogy: a numbered ticket at the bakery. If you hold up ticket 42 twice, you still get one loaf, not two.

Answer: the client sends `Idempotency-Key` (`^[A-Za-z0-9._-]{8,64}$`) with each payment. The first request with a key executes; a repeat with the same key and the same body is answered as a replay (HTTP 200, header `Idempotent-Replay: true`, the current state of that payment) and never charges again; the same key with a different body is 422 `idempotency_key_reused`. It protects against double clicks, lost responses and client retries.

Follow-up and trap: "Is a key enough?" No: a different key for the same order is a different request, which the order guard stops (Q-26). Trap: storing the response and replaying an old status; here the replay shows the current state.

Evidence: `IdempotencyRegistryTest` (13), `IdempotencyTest` (8), scenario S05-03, ADR-011.

### Q-10 Why is money a `long` in minor units?

Analogy: counting coins instead of measuring a chocolate bar. Coins never come out as 0.1 coin plus a bit.

Answer: INR 999.00 is `99900` (paise) in a `long`. Binary floating point cannot represent 0.1 exactly, so sums and percentages drift; integers do not. The valid range is 1 to 10,000,000, the currency is INR only, and fees use integer arithmetic rounded down: `PercentFee(200)` of 99900 is 99900 x 200 / 10000 = 1998, using `Math.multiplyExact` so an overflow throws instead of wrapping.

Follow-up and trap: "What about rounding of a percentage?" Rounded down, documented, and the same everywhere. Trap: using `BigDecimal` "to be safe" and then storing it as a double in JSON.

Evidence: `FeePolicyTest`, `PaymentValidationTest`, ADR-002.

### Q-11 What does UNKNOWN mean, and why is it not just FAILED?

Analogy: you post a parcel and the tracking page stays blank. You do not know whether it arrived. You must not post a second parcel (it might arrive twice) and you must not tell your friend it was lost; you ask the post office.

Answer: UNKNOWN means the provider did not answer within the guard timeout, so money may or may not have moved. Calling it FAILED invites the customer to pay again (a double charge); calling it SUCCEEDED ships goods that may be unpaid. So the payment sits in the explicit state UNKNOWN: the HTTP answer is 202, a second payment for the order is refused (409 `payment_in_progress`), a repeat with the same key is a replay that shows UNKNOWN, and reconciliation asks the provider and moves the payment to SUCCEEDED, DECLINED or FAILED.

Follow-up and trap: "How can a charge exist while the gateway does not know?" The simulated CardCo keyword `late` RECORDS the charge, then answers after 1500 ms; the 800 ms guard gives up first. Trap: a retry-on-timeout loop around a charge.

Evidence: `UnknownState`, `PaymentApiTest` (late card), `ReconciliationTest` (11), scenario S05-05, ADR-012.

### Q-12 What is a webhook, and why is it signed?

Analogy: a delivery person rings your bell to say "your parcel arrived". You only trust the message if the delivery person shows the company's stamp, because anyone can ring a bell.

Answer: for an asynchronous provider (UpiNet) the answer to a charge is only "accepted"; the real result arrives later as `POST /webhooks/{provider}` with `{"eventId","merchantRef","event"}`. The provider signs the raw body with HMAC-SHA256 and a shared secret and sends the lower-case hex in `X-Provider-Signature`. The gateway recomputes it over the exact bytes it received and compares in constant time; a missing or wrong signature is 401 and nothing changes. The simulated UpiNet calls back through an in-process emitter that signs with the same code.

Follow-up and trap: "Why raw bytes?" Re-serialising parsed JSON can change whitespace or key order and break the signature, so the controller never parses before verifying. Trap: verifying with `String.equals` (timing leak).

Evidence: `WebhookSignerTest` (6), `WebhookApiTest` (8), scenario S05-09, ADR-014, [12-SECURITY.md](12-SECURITY.md) 4.3 and 4.5.

### Q-13 Why does a duplicate request wait instead of failing?

Analogy: two children ask the teacher for the same sticker at the same moment. The second child waits a moment and then gets the same sticker answer, instead of being sent away to try again.

Answer: the duplicate gets the same `CompletableFuture` as the creator (`IdempotencyRegistry.Claim.awaitResourceId`) and waits at most `payplay.idempotency.wait-ms` (3000 ms, range 100 to 30000) for the payment id; then it answers 200 with the same payment. On timeout it is 503 `request_in_progress`; if the creator failed before a resource existed the waiter is released with 409 `idempotency_abandoned`, and the key is free for a retry. The wait is the price of giving the client a real answer rather than an error to retry.

Follow-up and trap: "What does the wait cost?" A held request thread, bounded by the creator's charge call (the claim is completed before the client's `waitMs` wait). Trap: an unbounded wait.

Evidence: `IdempotencyRegistryTest.awaitResourceIdTimesOutWith503RequestInProgress`, `abandonReleasesWaitersWith409AndFreesTheKey`, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.

### Q-14 What does the timeout guard do to the call after the timeout?

Analogy: an egg timer. When it rings you stop waiting and tell the cook to stop, but you still do not know whether the egg was cooked.

Answer: `TimeoutGuardProvider` submits the call to a virtual-thread executor and waits with `future.get(timeoutMs)`. On timeout it calls `future.cancel(true)`, which interrupts the vendor's sleep, and returns UNKNOWN `provider_timeout`. The vendor may or may not have charged: `late` charged first, `timeout` charged nothing. The guard never retries.

Follow-up and trap: "Does cancel stop the money?" No, it only stops the gateway's waiting and the vendor thread; a real call already on the wire cannot be unsent. Trap: assuming a cancelled call did nothing.

Evidence: `TimeoutGuardProviderTest.theTimeoutInterruptsTheVendorThread`, `ProviderContractTest.theLateKeywordIsUnknownButTheVendorHoldsTheCharge`, check C-05.

### Q-15 When is it 201, 202 or 200?

Analogy: a restaurant. 201: "your meal is ready" (a final answer). 202: "we took your order, it is still cooking". 200 with the replay header: "you already ordered this, here it is".

Answer: `POST /api/v1/payments` answers 201 when a payment was created and is final (SUCCEEDED, DECLINED, FAILED), 202 when created and not final (PENDING, UNKNOWN), and 200 with `Idempotent-Replay: true` for a repeat of an earlier request (the current state of that payment). 201 and 202 carry `Location: /api/v1/payments/{id}`. A DECLINED payment is still 201: the resource exists and the business outcome is in `status` (and `failureCode`, for example `insufficient_funds`).

Follow-up and trap: "Why not 402 for a decline?" Because the request succeeded in creating a payment; the body says what the provider decided. Trap: using 4xx for business outcomes and 5xx for provider trouble inconsistently.

Evidence: `PaymentController.pay`, `PaymentApiTest` (14).

### Q-16 What is in the error body, and why is it always the same?

Analogy: every school form has the same three boxes: number, short name, explanation. A teacher can sort them without reading each essay.

Answer: `{"status":409,"error":"order_already_paid","message":"..."}`. `status` repeats the HTTP status, `error` is a stable code that clients switch on, `message` is a fixed human text that never contains the request value, a stack trace or a class name (in particular never the instrument). Framework errors (404, 405) are mapped to the same body, an unexpected exception is a generic 500 and its detail goes to the log with the `X-Request-Id`. Every response has `Cache-Control: no-store`.

Follow-up and trap: "Can the message change?" Yes; clients must key on `error`. Trap: leaking the offending value in the message ("invalid instrument 4111...").

Evidence: `ApiExceptionHandler`, `InputHardeningTest.noErrorBodyLeaksInternals`, [12-SECURITY.md](12-SECURITY.md) 4.12.

### Worked example B1: a double click (basic)

A shopper double-clicks "Pay" for O1 (INR 999.00 = 99900). Both requests carry `Idempotency-Key: shop-click-0001` and the same body (CARD `tok_card_ok_001`), 10 ms apart.

1. Request A validates (order exists, INR, 99900 equals the order total, token valid), claims (`pay`, key) as FRESH, passes the order guard, creates `PAY-000001` (CREATED), publishes `payment.created`, applies SENT (PENDING), calls CardCo (approved), applies PROVIDER_SUCCESS (SUCCEEDED), completes the claim with `PAY-000001` and answers 201.
2. Request B validates, claims: NOT fresh, fingerprint matches, so it waits on the future (up to 3000 ms). When A completes, B answers 200 with `Idempotent-Replay: true` and the same body.
3. Counters you could read in `GET /lab/stats` (PREDICTED): `requests.byStatus.201` 1 and `.200` 1, `idempotency.replays` 1, `bus.byType.payment.created` 1, `bus.byType.payment.state_changed` 2, `receipts.issued` 1, vendor `charges` 1.
4. If the page had reloaded and generated a NEW key, B would not be a duplicate: it would reach the order guard and get 409 `order_already_paid` (after A succeeded) or 409 `payment_in_progress` (while A was still PENDING). Nothing is charged either way.

### Worked example B2: fee arithmetic and routing (basic)

Fees in integer minor units, rounded down (ILLUSTRATIVE only in the sense that O1, O2, O3 are the fixture; the arithmetic is exact): CardCo is `PercentFee(200)` = 2.00 percent, Walletly `PercentFee(100)`, ZenPay `FlatFee(1000)`, UpiNet `FlatFee(0)`.

| Order, method | Provider chosen by BY_METHOD | Fee shown in the payment |
|---|---|---|
| O1 99900, CARD | `cardco` | 99900 x 200 / 10000 = 1998 |
| O1 99900, WALLET | `walletly` | 99900 x 100 / 10000 = 999 |
| O1 99900, UPI | `upinet` | 0 |
| O2 250000, CARD | `cardco` | 250000 x 200 / 10000 = 5000 |
| O3 4950, CARD | `cardco` | 4950 x 200 / 10000 = 99 (99.0, no rounding needed) |

With ZenPay enabled (`--providers cardco,upinet,walletly,zenpay`) and routing LOWEST_FEE for CARD: O1 compares 1998 against 1000 and picks `zenpay`; O2 compares 5000 against 1000 and picks `zenpay`; O3 compares 99 against 1000 and picks `cardco`. The break-even is 50000: CardCo's fee is below 1000 for any amount under 50000, and at exactly 50000 both cost 1000 so the tie goes to the first name ascending, `cardco` (`RoutingStrategiesTest.lowestFeeTiesGoToTheFirstNameAscending`, `lowestFeeDependsOnTheAmount`). BY_METHOD always picks `cardco`; FAILOVER lists `cardco` then `zenpay`; a `provider` hint always routes to that provider alone. The fee in the payment is the FIRST candidate's fee and is not updated after a failover (a documented simplification).

### Worked example B3: reading an event history (basic)

`GET /api/v1/payments/PAY-000001/events` for an approved card payment (PREDICTED shape): `seq` 1: CREATED -> PENDING via SENT; `seq` 2: PENDING -> SUCCEEDED via PROVIDER_SUCCESS. For the declined card `tok_card_decline_001` the second line is PENDING -> DECLINED via PROVIDER_DECLINE, the payment has `failureCode` `insufficient_funds`, the HTTP answer to the pay call was 201, and the order is NOT blocked: a new attempt with another key is allowed. For the UPI payment `ok001@payplay` the first line is the same SENT, the pay call answers 202 PENDING, and about 200 ms later the webhook adds PENDING -> SUCCEEDED via PROVIDER_SUCCESS, plus the audit events `webhook.applied` and one receipt.

## Part I - Intermediate questions

### Q-17 Template Method versus Strategy: how do they differ in `AbstractProviderAdapter`?

Analogy: a recipe card with fixed steps where only "add the spice" changes (Template Method) versus choosing which whole cook makes the meal (Strategy).

Answer: `AbstractProviderAdapter.charge` is `final` and runs the fixed skeleton `validate -> toVendorRequest -> callVendor -> translate -> afterTranslate`, catching any `RuntimeException` in one place (`failure`): the vendor's own connection exception becomes NOT_PROCESSED `provider_down` (for a status query: UNKNOWN, because a query that cannot connect proves nothing), anything else UNKNOWN `provider_error`. A subclass only fills the hooks (CardCo codes, UpiNet strings, Walletly exceptions, ZenPay results). Template Method fixes the order of steps and varies the steps by inheritance, decided at compile time; Strategy swaps a whole algorithm by composition, decided at run time (routing and fees here). The skeleton is `final` precisely so that no adapter can skip the uniform failure translation.

Follow-up and trap: "Which would you choose for a new provider?" The hooks, because the skeleton is the safety contract. Trap: Template Method couples subclasses to the base class (fragile base class); `RegexMethodHandler` is the same idea in miniature (fixed validation, mask as hook).

Evidence: `AbstractProviderAdapter`, `CardCoAdapter`, `ProviderContractTest`, ADR-005.

### Q-18 Why builders for `PaymentRequest` and `ProviderCharge`?

Analogy: a custom-pizza order form. The kitchen checks that it is complete before it bakes.

Answer: both are immutable records with several same-typed strings (order id, instrument, provider hint) that are easy to swap by mistake. `PaymentRequest.builder()` and `ProviderCharge.builder()` give named setters and validate in `build()` (non-null fields, amount range, a required instrument), so an invalid object cannot exist. `ProviderCharge.toString` prints `instrument=***` so a log line cannot carry it. In `PaymentService.charge` the provider request is built once with `merchantRef` = the payment id and reused for every failover candidate.

Follow-up and trap: "Is a builder for two fields worth it?" No: item 13 says the pattern density is for teaching; ADR-009 says where it earns its place. Trap: a builder that validates nothing.

Evidence: `PaymentRequestTest` (8), `ProviderChargeTest` (`builderRejectsEveryMissingField`, `toStringNeverShowsTheInstrument`).

### Q-19 Where does the state table live, and why are the states singletons?

Analogy: every room has a sign on its door listing which other doors it connects to; the signs are printed once and shared by the whole building.

Answer: `AbstractPaymentState` declares `targetOf(trigger)`; each state class (for example `PendingState`) answers a target status or null with one `switch`. `accepts` and `next` are final in the base class and derived from `targetOf`, so a state cannot accept a trigger without a target. The states hold no per-payment data, so one instance each is shared by every payment and thread (`PaymentStates.of(status)`). The mutable part is the `Payment`: `apply` is `synchronized`, asks the current state for the next one, appends a `PaymentEvent` (sequence from 1) and calls `notifyAll` to wake `awaitSettled`.

Follow-up and trap: "What if two threads apply conflicting triggers?" Exactly one wins and the other gets `IllegalTransitionException`. Trap: putting per-payment fields into a state class.

Evidence: `PaymentStateTableTest.theExpectedMatrixHasExactlyNineteenAcceptedCells`, `PaymentTest.concurrentConflictingTriggersLetExactlyOneWin`, ADR-007.

### Q-20 Does the order of the decorators matter?

Analogy: coat then raincoat is not the same as raincoat then coat: the order decides what gets wet.

Answer: yes. `MeteredProvider(TimeoutGuardProvider(adapter))` puts the metrics OUTSIDE: they count what the core sees, so a guard timeout is counted as an UNKNOWN charge, and the (unaggregated) duration would include the wait. The reverse, `TimeoutGuardProvider(MeteredProvider(adapter))`, would record inside the abandoned call: the metric would describe what the vendor thread did after the gateway had already moved on (an interrupted call counted as UNKNOWN, or a late APPROVED counted after the caller concluded UNKNOWN). Choose the order by the question: "what did the gateway conclude" or "what did the vendor do". `MeteredProvider` also counts an exception as UNKNOWN and rethrows it.

Follow-up and trap: "Where is the order decided?" One place, `ProviderFactory.build`. Trap: adding a third decorator (a bulkhead) without deciding whether its rejection is counted.

Evidence: `MeteredProviderTest.anExceptionIsCountedAsUnknownAndRethrown`, `ProviderFactoryTest.everyBuiltProviderIsMetered`, `everyBuiltProviderIsGuardedByTheConfiguredTimeout`, ADR-006.

### Q-21 Open/Closed: what does it take to add ZenPay?

Analogy: adding a new colour of LEGO brick without reopening the boxes of the old ones.

Answer: a `ZenPayAdapter` (hooks over `ZenPayClient`'s own request and result types) and a `ZenPayBlueprint` component. It is registered only when `payplay.providers.enabled` lists it (`--providers cardco,upinet,walletly,zenpay`), after which `GET /api/v1/providers` shows four names, a `provider:"zenpay"` hint works, and LOWEST_FEE can pick it. `PaymentService`, `ProviderFactory` and the routing classes do not change; scenario S05-01 asserts through `changecost` that `core_provider_mentions` and `core_vendor_imports` are 0.

Follow-up and trap: "So nothing else changes?" Honestly, in THIS lab three things outside the pattern do: the simulated vendor itself must exist in `VendorSimulators`, and `scripts/start.sh` validates provider names against a fixed list of four. Trap: claiming Open/Closed means "no file anywhere changes".

Evidence: `ExtensibilityTest` (a test-only blueprint is discovered and routed to by the unchanged factory and core), scenario S05-01, ADR-004.

### Q-22 Liskov: how do the contract tests help?

Analogy: every cup in a set must hold water. A cup with a hole is not a cup, even if it looks like one.

Answer: any `PaymentProvider` must keep the same promises: NOT_PROCESSED means certainly nothing happened, UNKNOWN means ambiguous, a refund is idempotent by refund reference, a status query answers from the vendor's ledger. `ProviderContractTest` is an abstract suite run once per adapter (`CardCoAdapterContractTest`, `UpiNetAdapterContractTest`, `WalletlyAdapterContractTest`, `ZenPayAdapterContractTest`), so substitutability is tested rather than assumed.

Follow-up and trap: "Any weakness?" Yes, 17 section 8 item 21: `UpiNetAdapterContractTest` skips two inherited tests with `assumeTrue` because the `timeout` and `late` keywords do not exist for UPI, which is an LSP smell in the test suite (the base contract assumed keywords one adapter lacks); a cleaner design parametrises the keywords per adapter. Trap: Walletly is NOT idempotent by reference, so the contract may only require "follows the vendor's idempotency", and the gateway's own guards carry the duplicate protection.

Evidence: `ProviderContractTest` (14 contract tests that run once per adapter: 115 declared provider tests execute as 157 and `test.sh` reports skipped=2).

### Q-23 Interface Segregation: why three one-method ports?

Analogy: a children's TV remote with only the buttons they need, not the installer's remote with fifty.

Answer: `ChargePort`, `RefundPort` and `StatusPort` each have one method; `PaymentProvider` extends all three and adds `name()` and `capabilities()`. A client that only needs to ask "what happened to this reference" can depend on `StatusPort`, and a test fake can implement one port. Honestly, `PaymentService` and `Reconciler` depend on `PaymentProvider` today because the registry holds whole providers; the segregation pays off in tests and in a future read-only reconciliation component.

Follow-up and trap: "Is that segregation or ceremony?" It is cheap here and valuable when the status check becomes its own service. Trap: splitting an interface that every client uses entirely.

Evidence: `port` package, `FakeProvider` in the core tests, ADR-010.

### Q-24 Map GRASP to real classes.

Analogy: a school with clear jobs: the form teacher who knows the pupil (Information Expert), the office that registers new pupils (Creator), the front desk (Controller), the caretaker (Pure Fabrication).

Answer: Information Expert: `Payment` (it knows its refundable balance and applies its own refunds), `OrderCatalog` (it knows the orders). Creator: `PaymentService.createUnderOrderGuard` creates the `Payment` because it has the data. Controller: `PaymentService` is the use-case entry and `PaymentController` is a thin web controller. Pure Fabrication: `IdempotencyRegistry` and `PaymentStore` exist for technical needs, not business concepts. Low Coupling and Indirection: the `PaymentFacade` seam, `WebhookEmitter`, `ServiceBeans`. Protected Variations: the ports and `ProviderCapabilities` shield the core from vendor change. Polymorphism: the states and the strategies. High Cohesion: `WebhookSigner` does one thing.

Follow-up and trap: "How would you show it is not decoration?" `GET /lab/patterns` lists the classes with `exists:true` (reflection), and each group has a test. Trap: tagging a class with a principle it only brushes.

Evidence: `PatternCatalog`, `PatternCatalogTest` (3), scenario S05-11.

### Q-25 Why does failover happen only on NOT_PROCESSED?

Analogy: you ask friend A to buy a ticket. If A says "I was not even at the shop", ask friend B. If A says nothing, do NOT ask B: A may have bought it already.

Answer: the five outcomes carry safety information. NOT_PROCESSED (vendor refused the connection, nothing was sent) lets `PaymentService.charge` publish `payment.failover` and try the next candidate; the SENT trigger is applied once (`FailoverTest.sentIsAppliedOnlyOnceEvenAfterAFailover`). DECLINED is a definitive business answer: another provider would just be shopping for a yes. UNKNOWN never fails over, because a second provider could charge twice; the payment goes UNKNOWN and reconciliation decides. If the last candidate answers NOT_PROCESSED the payment is FAILED with the vendor code. Under FAILOVER routing, `tok_card_late_001` ends UNKNOWN with `zenpay` charges 0.

Follow-up and trap: "What about a blind retry on timeout?" Unsafe for charges; ADR-013 explains; retries belong with idempotent operations and breakers (a later week). Trap: treating every error as retryable.

Evidence: `FailoverTest` (7), scenario S05-04, ADR-013.

### Q-26 Idempotency key and order guard: why both?

Analogy: the bakery ticket number stops one customer taking two loaves with the same ticket; the "last cake" rule stops two different customers buying the last cake.

Answer: the key defends against the SAME request repeating (double click, lost response). The order guard defends against a DIFFERENT request for an order that is paid or being paid (a reload that generates a new key, two browser tabs, a retry with a fresh key after a timeout): another payment of the order that is SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED is 409 `order_already_paid`, one that is CREATED, PENDING or UNKNOWN is 409 `payment_in_progress`; DECLINED and FAILED do not block, so a shopper can try another card. The check and the creation run in one `synchronized (store.orderLock(orderId))` block, otherwise two concurrent requests could both pass the check; the slow provider call happens OUTSIDE the lock.

Follow-up and trap: "Does a guard failure consume the key?" No: the claim is abandoned, errors are never stored. Trap: guarding with a check outside the critical section.

Evidence: `OrderGuardTest` (6, including `concurrentRequestsWithDifferentKeysLetExactlyOnePaymentProceed` and `theOrderLockIsNotHeldWhileTheProviderIsCalled`), `IdempotencyTest` (8), scenario S05-03, ADR-011.

### Q-27 How does reconciliation resolve each provider answer?

Analogy: you call the shop and ask "did my order go through?" The shop's own record decides, not your guess.

Answer: `Reconciler.run` takes every payment that is PENDING or UNKNOWN and at least `payplay.reconcile.min-age-ms` old and asks the payment's provider `queryStatus(paymentId)`: APPROVED applies `RECONCILED_SUCCESS` (SUCCEEDED), DECLINED applies `RECONCILED_DECLINE` (DECLINED, the vendor's code), NOT_PROCESSED (the vendor has no record) applies `RECONCILED_FAILURE` with `failureCode` `not_found_at_provider`, and ACCEPTED_PENDING or UNKNOWN leaves the payment unchanged (counted in `stillUnknown`). Each resolution publishes `reconcile.resolved`. Then `ledgerMismatches` lists payments where gateway and vendor disagree on whether money moved.

Follow-up and trap: "Why is a status query against a down vendor UNKNOWN and not 'no record'?" Because concluding "nothing was charged" from a failed query would allow a second charge; the adapter makes the query's failure UNKNOWN on purpose. Trap: reconciling with a retry of the charge.

Evidence: `ReconciliationTest` (11), `ProviderContractTest.aDownVendorCannotAnswerAStatusQueryAndThatIsUnknownNotNoRecord`, scenarios S05-05 and S05-07, ADR-012.

### Q-28 What should a client do with a 202 and `UNKNOWN`?

Analogy: you handed cash to a shopkeeper and the lights went out. You do not hand over cash again; you wait for the lights and ask for the receipt.

Answer: do not pay again with a new key. Keep the `Idempotency-Key` and the payment id from the 202 body (and `Location`). Poll `GET /api/v1/payments/{id}`, or repeat the same request with the same key: it is a 200 replay that shows the current state. A second payment for the order is 409 `payment_in_progress` anyway. The resolution comes from reconciliation: `POST /api/v1/admin/reconcile` with the `X-Admin-Token` header (an operator action, not a customer one) moves UNKNOWN to SUCCEEDED, DECLINED or FAILED. In a real gateway a scheduled job does this and the merchant is told by a webhook or a poll.

Follow-up and trap: "Can the customer see it as paid?" Only a settled state counts; a UNKNOWN order must not be shipped and must not be re-sold. Trap: a client that treats every non-2xx and every 202 as "try again".

Evidence: scenario S05-05, `AdminApiTest`, `ReconciliationTest`, `PaymentApiTest` (late card).

### Q-29 In what order does the webhook handler check things, and why 2xx for "ignored"?

Analogy: a mailroom. First check the sender's stamp (authentic?), then read the letter (well-formed?), then look for the file (does it exist?), then ask "have we already filed this letter?", and only then act. A letter that is real but needs no action is still acknowledged so the sender stops phoning.

Answer: `WebhookProcessor.process`: (1) the provider must be enabled, else 404 `unknown_provider`; (2) the signature must be present and verify over the raw bytes, else 401 `webhook_signature_invalid`, before any parsing; (3) strict parse: exactly `eventId`, `merchantRef`, `event`, nothing else, a known event name, else 400 `invalid_webhook`; (4) the ids must match their patterns; (5) the payment must exist, else 404; (6) the event id is added to the per-provider seen-set (atomic `Set.add`): already there is `duplicate`; (7) the payment's provider must equal the path provider (`provider_mismatch`); (8) already in the target status is `already_applied`; (9) apply the trigger, and an illegal transition is `illegal_transition`. Steps 6 to 9 answer 200 with a `result` of `applied`, `duplicate` or `ignored` (plus a `reason`), and audit events `webhook.applied`, `.duplicate`, `.ignored`. 2xx for authentic-but-inapplicable events matters because a provider retries on non-2xx; a retry storm of something that will never apply helps nobody.

Follow-up and trap: "Is 'duplicate' recorded before the payment check?" Look carefully: the payment lookup (5) comes before the seen-set add (6), so an event for an unknown payment does not burn its event id. Trap: marking the event id as seen before authentication, which lets an attacker pre-register ids (unauthenticated callers never reach the set here).

Evidence: `WebhookProcessor`, `WebhookApiTest` (8), `WebhookSignerTest`, scenario S05-09, item 3 (unbounded seen-set, no replay window).

### Q-30 Describe the lock structure of `PaymentService.pay`.

Analogy: one key per order (the "last cake" lock), one tiny lock per payment diary, one lock per refund counter, and nobody phones the bank while holding any of them.

Answer: four levels, none held across a provider call. (1) `IdempotencyRegistry` uses a `ConcurrentHashMap` and a future per key; no lock held while the creator works. (2) The order guard, `synchronized (store.orderLock(orderId))`, covers only "is this order blocked? create the payment, add it to the store". (3) `Payment` has its own monitor: `apply`, `refund`, `awaitSettled` are `synchronized` on the payment and call nothing foreign inside. (4) `PaymentStore.refundLock(paymentId)` is a `ReentrantLock` that serialises refunds of one payment, because a refund involves a provider call and the refundable amount must not be double-spent; the provider call IS inside that lock. The charge itself, the slowest step, runs under no lock at all.

Follow-up and trap: "Any deadlock risk?" The order is always claim, order lock (released), payment monitor (short), so no cycle; the refund lock is only taken by refund and then briefly the payment monitor. The weakness: the refund lock has no timeout, so a slow provider holds up refunds of that payment (the guard bounds the call at the timeout). Trap: calling a listener or provider inside a `synchronized` block.

Evidence: `PaymentStore`, `PaymentService` (order guard around line 175, refund lock around 324), `PaymentTest.concurrentConflictingTriggersLetExactlyOneWin`, `RefundTest` concurrent refunds.

### Q-31 How does `waitMs` work, and what does it cost?

Analogy: you ask the waiter "I will stand here until the pizza is ready, but only five minutes." You get your answer sooner, and you block the counter for as long as you stand.

Answer: `POST /api/v1/payments?waitMs=N` (integer 0 to 5000, default 0; otherwise 400 `invalid_wait`). After the claim is completed, `awaitConfirmation` waits only if the payment is still PENDING (UPI), calling `Payment.awaitSettled(N)`: a `wait` on the payment monitor in a loop with a deadline, woken by `notifyAll` in `apply` when the webhook lands. The simulated UpiNet confirms after about 200 ms, so `waitMs=2000` answers 201 SUCCEEDED after about 200 ms, while `waitMs=0` answers 202 PENDING immediately. The cost is a request thread held for up to N ms; by Little's law, in-flight requests = arrival rate x hold time.

Follow-up and trap: "What if the webhook never comes?" The wait ends at N, the answer is 202 PENDING and reconciliation resolves later. Trap: `wait(0)` means forever; the code rounds the remaining time up to at least one millisecond to avoid exactly that.

Evidence: `PaymentTest` (awaitSettled cases), scenario S05-07, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5 and experiment P-03.

### Q-32 What is the "total last" rule for counters?

Analogy: a scoreboard where the TOTAL light turns on only after all the individual lights. If you see the total, you can trust that the parts are already there.

Answer: `ProviderMetrics.record` increments the per-outcome counter and the operation counter first and `calls` last; `snapshot` reads `calls` first and the rest after. A reader that sees `calls = n` therefore sees at least n outcome counts, so `approved + declined + ... >= calls`, never fewer. `PaymentEventBus.publish` does the same: the per-type count is incremented after all listeners ran, so a reader that sees the count also sees the listener failures that event caused. No lock is needed; ordering of atomic operations gives a safe inequality, not a consistent snapshot.

Follow-up and trap: "Is the snapshot consistent?" No: the counters can move between reads; the guarantee is only the one-sided inequality. Trap: asserting equality in a concurrent test.

Evidence: `ProviderMetricsTest` (concurrent increments), `PaymentEventBusTest`, check C-06 reading order.

### Q-33 Strict reader or tolerant reader?

Analogy: a strict teacher marks a form invalid if there is an extra box ticked; a tolerant one ignores extra boxes. For money, the strict teacher prevents surprises.

Answer: the payments API is strict. `BodyReader` parses the body itself, not through Spring's converter, so strictness does not depend on a framework default: duplicate keys and trailing tokens are 400 `malformed_json`; an unknown property, a missing property or a wrong JSON type is 400 `invalid_request` (a number is never coerced into a string, a string never into the amount, a fraction never into the integer amount); invalid UTF-8 is rejected; `Content-Type` must be `application/json` with UTF-8 only (415 otherwise). Why strict: a misspelt `ammount` must fail loudly rather than be silently ignored, and ambiguity (duplicate keys) is a classic smuggling and double-meaning trick. The trade-off: a strict server is harder to evolve (adding a field is a breaking change for clients that send it early), so evolution needs versioned paths or an explicit compatibility rule (Q-50).

Follow-up and trap: "What about responses?" Clients should be tolerant readers of responses (ignore unknown fields) and servers strict readers of requests. Trap: configuring `FAIL_ON_UNKNOWN_PROPERTIES` and assuming the rest is strict.

Evidence: `InputHardeningTest` (11), `StrictJsonTest` (the webhook parser), [12-SECURITY.md](12-SECURITY.md) 4.10.

### Q-34 Why is the body limit checked before the admin token?

Analogy: a security guard at the door checks that you are not carrying a sofa before he even looks at your badge. The sofa is a problem whoever you are.

Answer: `BodyLimitFilter` runs early (`HIGHEST_PRECEDENCE + 30`) for POST under `/api/v1/` and `/webhooks/` and decides from the `Content-Length` header alone: missing header (chunked or unknown) is 411 `length_required`, a non-numeric or negative value is 400, above 4096 bytes is 413 `payload_too_large`. It never reads the body. So an unauthenticated client cannot make the server buffer or parse a large body, and the rejection costs nothing. `BodyReader.readBytes` still reads at most 4097 bytes as a second line (a lying `Content-Length`). The one exception is the body-less `POST /api/v1/admin/reconcile`: a plain command line client sends no `Content-Length` for an empty POST, so a missing header (without `Transfer-Encoding`) is tolerated there; a chunked request is still 411.

Follow-up and trap: "Does an oversize request with a wrong token get 401 or 413?" 413: the filter runs first. That is deliberate, and it also means size errors reveal nothing about authentication. Trap: authenticating by reading the body (a signature over the body forces you to read it, so the limit must come first; that is also why the webhook is limited too).

Evidence: `BodyLimitFilter`, scenario S05-12, `InputHardeningTest`, check C-15.

### Worked example I1: a webhook arrives twice and then late (intermediate)

PAY-000002 is a UPI payment (`ok001@payplay`), PENDING. UpiNet's emitter signs `{"eventId":"evt-0001","merchantRef":"PAY-000002","event":"payment.succeeded"}` and posts it to `/webhooks/upinet`.

1. First delivery: provider enabled, signature verifies, strict parse ok, payment found, `evt-0001` is new, provider matches, status PENDING differs from SUCCEEDED, SENT-then-success is legal. Result 200 `applied`, status SUCCEEDED, audit event `webhook.applied`, one receipt (PREDICTED).
2. The provider retries the same body (it did not trust our 200): signature fine, `evt-0001` already seen, answer 200 `duplicate`, payment unchanged, audit `webhook.duplicate`, still one receipt.
3. A different event id, `evt-0002`, with `payment.succeeded` for the same payment (a provider bug): new id, but the status is already SUCCEEDED, so 200 `ignored` with reason `already_applied`.
4. `evt-0003` with `payment.failed` for a SUCCEEDED payment: SUCCEEDED does not accept PROVIDER_FAILURE, so the transition is illegal; the answer is 200 `ignored` with reason `illegal_transition`. Money has not moved backwards.
5. The same body signed with another secret, or sent with a flipped hex digit: 401, nothing recorded (not even a duplicate mark).
6. What the lab does NOT stop (item 3): a replay of an old signed body with a FRESH event id is accepted at step 1 conditions, because there is no timestamp or replay window; and the seen-set grows without bound.

### Worked example I2: two shoppers, one cake (intermediate)

Two tabs both try to pay O2 (250000) with different keys `tab-a` and `tab-b` at the same instant, both CARD `tok_card_ok_001`.

1. Both validate and both claim as FRESH (different keys, different scopes of idempotency).
2. Both reach `synchronized (store.orderLock("O2"))`. One thread enters first (say tab-a), finds no blocking payment, creates `PAY-000003` (CREATED) and leaves the lock. The other (tab-b) enters, finds `PAY-000003` in CREATED, a blocking state, and throws 409 `payment_in_progress`.
3. tab-b's `finally` abandons its claim, so key `tab-b` is free again and no payment was created for it. tab-a charges CardCo (approved) and answers 201.
4. If tab-b retries `tab-b` afterwards, the order is SUCCEEDED, so the answer is 409 `order_already_paid`. If tab-a had been DECLINED, tab-b's retry would be allowed: a declined payment does not block, a new payment is created.
5. Counters (PREDICTED): vendor `charges` 1, `payments` 1 for O2, idempotency claims 2, one claim abandoned.

What proves it: `OrderGuardTest.concurrentRequestsWithDifferentKeysLetExactlyOnePaymentProceed` races threads with different keys against one order and asserts exactly one payment proceeds. Without the lock the check and the create would interleave and both would pass.

### Worked example I3: refund arithmetic and a repeated refund (intermediate)

O1 was paid with CARD, 99900, SUCCEEDED. The merchant posts `POST /api/v1/payments/{id}/refunds` with key `refund-0001` and body `{"amount":30000,"reason":"damaged"}`.

1. Allowed: the status is SUCCEEDED, the amount is at least 1 and at most the refundable 99900. The refund lock for this payment is taken, a refund id is allocated (once per key plus fingerprint), CardCo's refund is asked (idempotent by that reference) and approves, and the payment becomes PARTIALLY_REFUNDED with `refundedAmount` 30000 and `refundable` 69900. The answer is 201.
2. A repeat of `refund-0001` with the same amount and reason is a replay: 200 with `Idempotent-Replay: true`, the same refund id, nothing more is refunded.
3. The same key with another amount is 422 `idempotency_key_reused` (the fingerprint covers payment id, amount and reason).
4. Refunding 69901 now is 422 `refund_exceeds_captured`; refunding 69900 is allowed and the payment becomes REFUNDED (trigger REFUND_FULL). A further refund is 409 `invalid_refund_state`, because only a succeeded or partially refunded payment can be refunded; the same code answers a refund of a DECLINED payment. An amount below 1 is 400 `invalid_refund_amount`.
5. If the provider declines the refund the answer is 422 `refund_declined`; if it is down or ambiguous the answer is 502 (provider unavailable), nothing is recorded, and the claim is abandoned so the same key can be retried. 17 section 8 item 9 is the catch: a refund that did happen at the vendor stays invisible until that retry (the vendor dedupes by refund reference), see Q-41. Item 18 is why two refunds of one payment queue behind the lock.

## Part A - Advanced questions

### Q-35 When should you NOT use these patterns?

Analogy: do not buy a truck to carry one loaf of bread, and do not carry a hundred loaves on a bicycle.

Answer: item 13 says it openly: the lab's pattern density (about thirteen patterns for four providers and a handful of rules) is for teaching and is more than a real service of this size would carry. Rules of thumb: Strategy when there are at least two real, changing algorithms chosen at run time (routing and fees are; the "method handler" is borderline); Factory/Registry when providers are discovered or configured (they are); Decorator when cross-cutting behaviour wraps many implementations (guard and metrics do); Observer when there are independent consumers (audit, receipts, stats), but a synchronous bus is a trap if consumers can be slow (Q-37); State when the transitions are numerous and policy-heavy (19 of 80 cells; a table would also do, Q-38); Builder only for many same-typed parameters. For each pattern, ADR-003 to ADR-010 name the cost and the alternative that was rejected.

Follow-up and trap: "What is the smallest version of this service?" One class with a `switch` over status and a provider interface with two methods: perhaps a third of the code, and fine until the third provider and the fifth rule. Trap: arguing that more patterns equals better design.

Evidence: item 13, ADR-003 to ADR-010, `PatternCatalog`.

### Q-36 What did the refactor actually buy, in changed files?

Analogy: how many rooms must you repaint to add a new colour of sofa? In the old house, all of them; in the new house, one.

Answer: the repository contains a deliberately coupled baseline (`LegacyPaymentProcessor`: provider names, vendor clients and status strings in one class, polling UPI by blocking) and the refactored engine. `changecost` (`ChangeCostCommand`) is a crude static text scan of the sources of three package groups, `core`, `legacy` and `provider`: per group it prints the number of files and lines, the `branches` (occurrences of `if (`, `else if`, `switch (`, `case ` and `?`), the `provider_mentions` (the words cardco, upinet, walletly, zenpay) and the `vendor_imports` (lines importing `provider.vendor`). The point is the contrast: the legacy group has the provider names and vendor imports spread through its branches, while the refactored `core` has 0 provider mentions and 0 vendor imports, so adding a provider touches no core file; S05-01 asserts exactly that and S05-06 shows the legacy numbers next to it. It is a text scan (comments and string literals are counted too), an indication of coupling, not a time measurement and not a quality metric; it says nothing about changes nobody predicted.

Follow-up and trap: "Is the comparison fair?" Not entirely: the baseline was written to be coupled (a strawman risk), which is why the architecture tests and parity tests (`LegacyParityTest`) matter more than the counts. Trap: quoting the counts as evidence without saying what they count.

Evidence: `ChangeCostCommand`, `LegacyParityTest`, scenario S05-06, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

### Q-37 Observer, outbox, and a synchronous bus: what is the trap?

Analogy: a town crier who reads the news to ten people in turn. If the fifth person asks him to wait while he finds his glasses, the next five wait, and so does the crier's next job.

Answer: `PaymentEventBus` delivers on the publisher's thread, in subscription order. Exceptions are isolated (caught, counted in `listenerFailures`, the next listener still runs), but time is not: a slow listener delays the payment request that published the event, and a listener that blocks on a lock held by the publisher could deadlock. Item 11 records this. The same bus on the UPI scheduler thread (the webhook emitter) would delay every later confirmation behind it. Correct designs: (a) keep listeners fast and local (the lab's audit, receipts and stats are in-memory appends); (b) hand off to an executor with a bounded queue (a decision about what to drop); (c) a transactional outbox: write the event in the same transaction as the state change, and a relay publishes it at least once (consumers must be idempotent). The outbox buys durability and decoupling at the cost of latency and duplicate handling. A synchronous in-process bus is acceptable only when no listener can block and loss at crash is acceptable.

Follow-up and trap: "Is a listener failure ever visible to the payer?" No by design; to the operator yes, via `bus.listenerFailures` in `/lab/stats`. Trap: assuming isolation of exceptions means isolation of failure.

Evidence: `PaymentEventBusTest`, ADR-008, item 11, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 6 and experiment P-05.

### Q-38 State classes, an enum switch, or a transition table?

Analogy: signs on every door (classes), a single map on the wall (table), or the caretaker's memory (a big switch). All work; they fail differently.

Answer: this lab uses State classes (`PendingState` etc.) so the table is spread over eight small files, each easy to test, with `accepts` and `next` final in `AbstractPaymentState`. The 80-cell expectation (8 states x 10 triggers, 19 accepted) is written once in `PaymentStateTableTest` as data, independent of the code, which is the safety net. Alternatives: an enum with a `switch` is the least code and perfectly adequate here; a table (`Map<Status, Map<Trigger, Status>>`) makes the whole machine visible on one screen and can be loaded or verified; state classes win only when states carry behaviour, which here they do not (they hold no data and only answer `targetOf`). Honest assessment: a table would have been simpler; the classes are there to teach the pattern (item 13).

Follow-up and trap: "How do you guarantee nobody forgot a cell?" The exhaustive 80-cell test, and `Trigger` and `Status` enums so a new value breaks the test. Trap: believing the pattern itself makes illegal transitions impossible: the test does.

Evidence: `PaymentStateTableTest` (9), ADR-007.

### Q-39 How do you enforce Dependency Inversion with a plain JUnit test?

Analogy: a rule on the school gate that says "no visitors from the factory next door past this line", checked by a guard every morning, not remembered by the teachers.

Answer: `ArchitectureRulesTest` (7 tests, no ArchUnit) walks `src/main/java/com/senior/payplay` with `java.nio`, extracts every reference to a project package (an `import` line OR a fully qualified name in code; comment lines are skipped, so the rule cannot be bypassed by writing the qualified name), and asserts the rules: `domain` and `domain.state` import nothing else of the project; `core` imports nothing from `provider.vendor`, `legacy`, `api`, `config`, `lab`; `port` imports only `domain` and `provider.fee`; `provider.vendor` imports nothing from `core`, `api`, `legacy`; `api` reaches into neither `provider.vendor` nor `legacy`. The first test asserts the tree exists and each checked package has files, so none of the rules can pass because nothing was scanned; another test checks the extractor itself.

Follow-up and trap: "What does it NOT check?" It checks packages, not classes, and not cycles: 17 section 8 item 25 records that `provider` and `provider.vendor` form a cycle the test allows. It also depends on the working directory (Surefire sets it to the module folder). Trap: an architecture rule nobody tests is a wish; a rule tested by a regex that misses qualified names is a false comfort.

Evidence: `ArchitectureRulesTest`, ADR-010, item 25.

### Q-40 Where are SRP and DIP still fuzzy in this design?

Analogy: a tidy kitchen that still has one drawer where everything ends up.

Answer: honest candidates. `PaymentService` is the orchestrator of pay, refund, reconcile, webhook and views behind the `PaymentFacade` seam: it delegates to `WebhookProcessor`, `Reconciler`, `Transitions`, `PaymentStore`, but it still holds validation, the order guard, the failover loop and the refund flow, a big class with several reasons to change. `ServiceBeans` is the composition root, which is allowed to know everything, but it also decides which engine (refactored or legacy) is active, the provider list and the routing, which is policy in a wiring class. `PaymentController` reads the idempotency header after the body shape (item 24), a small ordering wart. For DIP: the core depends on ports and `PaymentProvider`, but `ProviderRegistry` and `ProviderFactory` live in the `provider` package that the core imports, and the cycle of item 25 shows the boundary is not perfect.

Follow-up and trap: "What would you split first?" The refund flow (its own lock and its own rules) into a `RefundService`, because it changes for different reasons than charging (item 18). Trap: defending a design as pure; name the drawers.

Evidence: `PaymentService`, `ServiceBeans`, item 13, 18, 24, 25.

### Q-41 A refund call times out: what is the state of the world, and what do you do?

Analogy: you asked the shop to return money to a customer and the phone line died. You do not know whether the shop did it. You must not send the money again yourself, and you must not tell the customer "no".

Answer: in the lab the guard turns the timeout into UNKNOWN, `askProviderToRefund` returns it, and `refundLocked` answers 502 (provider unavailable) WITHOUT recording the refund: nothing is stored and the claim is abandoned, so the same key can be retried. Retrying is safe because the refund reference (allocated once per key and fingerprint, `store.refundIdFor`) is the same, and CardCo dedupes refunds by reference. The danger is item 9: if the refund DID happen at the vendor, the gateway shows the payment as not refunded until the retry succeeds, so the books can disagree. Better designs: record a REFUND_PENDING (or UNKNOWN) with the reference BEFORE the call, answer 202, and let the reconciler query the refund by reference; never reduce the refundable amount before the vendor confirms but also never allow a second refund of the same money while one is pending. Item 18 adds that the refund lock is held across the call, so a hanging vendor queues the refunds of that payment (bounded in the lab by the guard timeout).

Follow-up and trap: "Does Walletly dedupe?" Not by reference (see the contract notes): there the gateway's own guards (lock, refundable balance, key fingerprint) carry the protection, which is why the order of checks matters. Trap: a blind retry loop for refunds across vendors that do not dedupe.

Evidence: `RefundTest.anUnavailableProviderIs502AbandonsTheClaimAndTheRetryReusesTheRefundReference`, `RefundTest.refundsOfOnePaymentAreSerializedSoTheTotalNeverExceedsTheCapture`, items 9 and 18.

### Q-42 Design the reconciliation job properly.

Analogy: a night accountant who re-adds the day's receipts against the bank's statement, and who never throws away a receipt that does not match.

Answer: the lab's `Reconciler.run` is a single pass on demand (item 4: no schedule, no backoff, no alert) that queries every PENDING or UNKNOWN payment older than `payplay.reconcile.min-age-ms` (the age guard stops it from racing a payment still in its normal flow), one provider call each, applying `RECONCILED_*` triggers. A production job: (1) selects by age and by state with an index and a bound on the batch; (2) queries with a per-call deadline and treats a failed query as "still unknown", never as "not found" (the adapter already enforces that); (3) uses backoff per payment and an upper age after which a human is alerted; (4) is idempotent and safe to run twice (the transition table gives that: a second RECONCILED trigger on a settled payment is an illegal transition, caught as not applied); (5) emits metrics (resolved, stillUnknown, age of the oldest UNKNOWN); (6) separately compares totals against the provider's settlement file (Q-53). Pitfall in the lab: item 17 (a payment decided by a webhook between read and resolve is counted as stillUnknown) and item 16 (a degraded vendor makes a false ledger mismatch).

Follow-up and trap: "Who decides when a payment is abandoned for good?" A business rule with a human in the loop; the code never invents a final answer. Trap: reconciling on a timer without the age guard.

Evidence: `ReconciliationTest` (11), `Reconciler`, scenario S05-07, items 4, 16, 17, ADR-012.

### Q-43 What does "exactly-once" mean here, honestly?

Analogy: a lift button. Pressing it five times does not call five lifts, but only because the lift remembers that the call is already registered. The remembering is the feature, not the pressing.

Answer: there is no exactly-once delivery over an unreliable network; there is at-least-once delivery (clients retry) plus an idempotent effect (the retries are recognised). Here the effect "one payment per order" is built from three pieces: the idempotency key (the same request repeated yields the same payment), the order guard (a different request for a paid or in-flight order is refused) and the vendor-level idempotency (CardCo and UpiNet dedupe by merchant reference, which is the payment id). The effect holds only while the memory holds: item 1 and 7 say the registry is in memory, never expires and is lost at restart, so after a restart the same key is FRESH again and the order guard also forgot the payment, so a second charge is possible. A real design stores the key, fingerprint and result in the same durable transaction as the payment.

Follow-up and trap: "What if the process crashes between the vendor call and the store write?" The vendor has the money and the gateway has no record: reconciliation by merchant reference is the repair, and writing the payment as CREATED BEFORE calling the vendor makes that possible. Trap: claiming a key makes the payment exactly-once.

Evidence: `IdempotencyRegistryTest` (13), `IdempotencyTest` (8), `DuplicatesCommand` (lab tool that fires concurrent duplicates), scenario S05-03, items 1 and 7, ADR-011.

### Q-44 What is missing from the webhook security beyond the HMAC?

Analogy: a signed letter proves who wrote it, not when. Someone can photocopy yesterday's signed letter and post it again.

Answer: the lab verifies the signature in constant time over the raw bytes, strictly parses and dedupes by event id. Item 3 lists what is missing: (1) no timestamp in the signed material and no tolerance window (about five minutes), so an old valid body with a fresh `eventId` is accepted; the usual fix signs `timestamp.body` and rejects a stale or future timestamp; (2) the seen-set is unbounded and in memory; a bounded store with a TTL equal to the replay window is the fix; (3) one shared secret for all providers, so a leak of one vendor's side forges all; per-provider secrets and a rotation scheme with two active keys fix it; (4) no source address allow-list or mTLS (a second factor, never a replacement); (5) the payload is trusted for the payment reference: a signed event for a payment of another provider is rejected as `provider_mismatch`, but the amount is not checked at all, so a real design confirms by querying the provider (`queryStatus`) before settling money. The lab keeps a lab-level protection: loopback binding and a per-start random secret.

Follow-up and trap: "Why compare in constant time?" To avoid a timing oracle that reveals a correct prefix byte by byte; `MessageDigest.isEqual` does it (check C-04). Trap: comparing hex strings with `equals`, or logging the expected signature on failure.

Evidence: `WebhookSignerTest` (6), `WebhookApiTest` (8), `WebhookTest` (12), item 3, [12-SECURITY.md](12-SECURITY.md) 4.3 to 4.6 and section 12.

### Q-45 Race analysis: two threads, one idempotency key.

Analogy: two people reach for the last ticket stub in the box at the same moment; the box can hold only one person's hand at a time.

Answer: `claim` does `entries.putIfAbsent(Key(scope,key), mine)`, which is atomic: exactly one thread gets `null` (fresh); the other gets the existing entry and a duplicate claim holding the same future. Cases. (a) Creator completes, duplicate waits and receives the id: 200 replay. (b) Creator fails before a resource exists: `abandon` takes the entry's monitor, checks `future.isDone()`, REMOVES the entry first and then completes the future exceptionally; waiters get 409 `idempotency_abandoned`, and a retry that arrives after the release finds the slot free (that is why the removal comes first). (c) `abandon` racing `complete`: both take the entry monitor; whichever is first wins; if `complete` won, `abandon` sees `isDone` and leaves the entry (a resource exists and the entry must stay); if `abandon` won, `complete` finds the future done and its call has no effect (the creator calls it only when the payment exists, so in practice the `finally` abandons only when `settled` is false). (d) A duplicate with a different body gets `fingerprintMatches=false` and a 422 `idempotency_key_reused`, without waiting. (e) Duplicate times out: 503 `request_in_progress`; the interrupt flag is restored when interrupted.

Follow-up and trap: "Could a retry slip in between `entries.remove` and `completeExceptionally`?" It would claim fresh and proceed, which is correct (the first attempt is dead); only the waiters of the old entry see the abandonment. Trap: a check-then-put with `containsKey` (a race), or completing the future outside the monitor.

Evidence: `IdempotencyRegistryTest` (13: `thirtyTwoThreadClaimRaceGivesExactlyOneFreshClaim`, `abandonReleasesWaitersWith409AndFreesTheKey`, `abandonAfterCompleteKeepsTheEntry`), `IdempotencyTest`, `PaymentService.pay`.

### Q-46 Why virtual threads in the guard, and what is missing?

Analogy: hiring a day-labourer for every phone call is cheap, but if every call hangs on the line for a minute you have a thousand labourers waiting.

Answer: `ProviderFactory` owns one `Executors.newVirtualThreadPerTaskExecutor()` for all guards. A virtual thread is cheap and parks on `Thread.sleep` or a blocking call without holding an OS thread, so waiting out a vendor call costs memory, not a platform thread, and `future.cancel(true)` interrupts it. What is missing is a bulkhead (item 8): there is no limit on how many abandoned vendor calls exist at once. A slow vendor with a 800 ms timeout and a 1500 ms vendor delay leaves each abandoned call alive until it is interrupted (the interrupt ends the sleep at once in the simulator; a real blocking socket read may ignore an interrupt for a long time). So the guard bounds the CALLER's wait but not the vendor-side backlog. A bulkhead (a semaphore or a bounded pool per provider with `tryAcquire` and an immediate NOT_PROCESSED `provider_busy` when full) bounds it and also protects the other providers. The lab cannot show exhaustion because the fixture has three orders and the order guard allows one in-flight payment per order ([11-PERFORMANCE.md](11-PERFORMANCE.md) 5.4).

Follow-up and trap: "Does a virtual thread solve a synchronized block problem?" Pinning: a virtual thread blocked inside `synchronized` could pin its carrier on older JDKs; Java 21 does pin, so keep blocking calls outside `synchronized` blocks (the payment monitor in this code never wraps a blocking call). UNVERIFIED on the target JDK; see check C-05. Trap: reading "virtual threads" as "unlimited concurrency".

Evidence: `TimeoutGuardProvider`, `ProviderFactory`, `TimeoutGuardProviderTest`, item 8, C-05, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 8.

### Q-47 One scheduler thread and a synchronous bus: what is the interaction?

Analogy: one postman delivers every letter in the town, and at each door he also waits while the householder reads the letter aloud. A slow reader delays the whole round.

Answer: the simulated UpiNet confirms with a scheduled task on a single scheduler thread of `VendorSimulators` (check C-06: it orders confirmations and stops at shutdown). The task `confirm` writes the ledger first, then calls the emitter OUTSIDE the vendor lock; `InProcessWebhookEmitter` signs the body and calls `facade.webhook`, so the whole webhook path (signature, parse, apply, publish to the synchronous bus and its listeners) runs on that one thread. A slow listener therefore delays every later confirmation, not only the payment that caused it, and the effect shows as a longer `waitMs` wait for unrelated payments. Protection that exists: an exception in the emitter is caught and counted (`emitFailures`) so it cannot kill the scheduler thread; a reset bumps a generation counter so stale confirmations do nothing. A real provider delivers over HTTP from its own infrastructure and the gateway answers fast (verify, enqueue, 2xx), doing the work asynchronously.

Follow-up and trap: "Can the lab show the slowdown?" Not with the shipped listeners (all in-memory appends); [11-PERFORMANCE.md](11-PERFORMANCE.md) section 6 says so and makes no size claim. Trap: doing business work inside the webhook handler and answering 2xx last.

Evidence: `UpiNetGateway.confirm`, `InProcessWebhookEmitter`, `AsyncConfirmationTest` (6), C-06, item 11.

### Q-48 Blocking poll, `waitMs`, or client polling?

Analogy: standing at the oven door watching the cake (blocking poll), standing by the oven until the bell rings but at most five minutes (`waitMs`), or going away and coming back to check every so often (client polling).

Answer: the legacy engine polls UpiNet's status every 50 ms for up to 2500 ms inside the request (about 50 vendor calls per payment), and if the answer has not arrived it leaves the payment PENDING for ever because it has no webhook support: it costs a held thread AND vendor load AND loses the answer. The refactored engine accepts the payment, returns PENDING, and the webhook settles it; `waitMs` (0 to 5000) lets a caller who wants a synchronous answer wait on the payment's monitor: no vendor load, immediate wake-up at the webhook, a held thread for at most `waitMs`. Client polling (`GET /api/v1/payments/{id}`) holds no server thread between requests, costs one cheap read per poll and tolerates a long wait. Choose by who is waiting: a human at a checkout page typically gets `waitMs` of a couple of seconds, then falls back to polling; a back-office caller polls. Little's law gives the cost of the held thread: in-flight = arrival rate x wait ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 5).

Follow-up and trap: "Can `waitMs` hurt?" Yes: with a thread-per-request server a flood of `waitMs=5000` requests holds that many threads; the cap of 5000 and the order guard (one in-flight payment per order) bound it in the lab; a real service sets an admission limit. Trap: wait loops without a deadline, or `wait(0)`.

Evidence: `LegacyPaymentProcessor` (lines about 232 to 265), `Payment.awaitSettled`, scenario S05-07, `LegacyParityTest`.

### Q-49 Design an idempotency API for payments.

Analogy: a cloakroom ticket. Hand in the same ticket twice and you get the same coat back; hand in a different ticket for the same coat and the attendant asks questions.

Answer: the contract in this lab: a required `Idempotency-Key` header on `POST /api/v1/payments` and on `POST /api/v1/payments/{id}/refunds`, validated (400 when missing or malformed); the key is scoped per operation (`pay` and `refund` are independent namespaces); the registry stores a fingerprint of the semantic request (a SHA-256 over the validated fields, not the raw bytes, so whitespace and key order do not matter); same key plus same fingerprint is a replay (200, `Idempotent-Replay: true`, the CURRENT state of the resource, not a frozen response); same key plus different fingerprint is 422 `idempotency_key_reused`; a concurrent duplicate waits up to `payplay.idempotency.wait-ms`; errors and failed attempts are not stored, so a client can retry; the key space is per merchant in a real API (here there is a single implicit merchant). Missing in the lab: expiry (typically 24 hours) and durable storage (items 1 and 7), and the 'which fields count' decision must be documented because it decides what a repeat means.

Follow-up and trap: "Replay the stored response or the current state?" Stored response is the classic (identical bytes), current state is friendlier for polling but the replay then changes over time; both are defensible if documented. Trap: keying on a client timestamp or deriving the key from the body (the client then cannot make two deliberate identical payments).

Evidence: ADR-011, `PaymentController`, `IdempotencyTest`, `InputHardeningTest.anInvalidIdempotencyKeyIs400`, scenario S05-03.

### Q-50 How do you evolve the payment API without breaking clients?

Analogy: a restaurant menu. Adding a new dish is easy; renaming "chicken" to "poultry" without telling anyone breaks every regular's order.

Answer: three kinds of change. (1) Add a response field: safe if clients are tolerant readers; the lab's own CLI reads only what it needs. (2) Add a request field: a new OPTIONAL field is compatible for old clients (they simply do not send it) but a newer client sending it to an older server is rejected, because `BodyReader` rejects unknown properties on purpose (it fails loudly instead of paying without the new option); a new REQUIRED field breaks every old client. (3) Add an enum value (a new `PaymentStatus` such as AUTHORISED): breaks clients with an exhaustive `switch`, so announce it, put it behind a version or an opt-in header, and document that clients must handle unknown statuses. The `/api/v1` prefix is the lever for real breaks; additive changes need a changelog and a deprecation policy (with `Sunset` dates) for removals.

Follow-up and trap: "Strict server, tolerant client: contradiction?" No: the server must not guess what a request meant (money), the client may ignore what it does not understand in a response (display). Trap: versioning every small change, or never versioning.

Evidence: `BodyReader`, `PaymentStatus`, `InputHardeningTest`, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

### Worked example A1: a late card, from UNKNOWN to SUCCEEDED (advanced)

Setup: default runtime, `tok_card_late_001` for O3 (4950), guard timeout 800 ms, vendor delay 1500 ms, `payplay.reconcile.min-age-ms=0`.

1. t=0: `POST /api/v1/payments` key `late-0001`. Claim fresh, order guard passes, `PAY-000001` CREATED, SENT makes it PENDING, CardCo's late behaviour RECORDS the charge, then sleeps 1500 ms.
2. t=800 ms: the guard's `future.get` times out, `cancel(true)` interrupts the sleeping vendor thread, the adapter-level outcome is UNKNOWN `provider_timeout`. `MeteredProvider` counts one UNKNOWN charge. `PaymentService` applies PROVIDER_TIMEOUT: PENDING becomes UNKNOWN. No failover (only NOT_PROCESSED fails over). The claim completes; the answer is 202 UNKNOWN (PREDICTED).
3. A client retry with the same key is a 200 replay showing UNKNOWN. A different key for O3 is 409 `payment_in_progress`. A refund attempt is 409 `invalid_refund_state`.
4. `POST /api/v1/admin/reconcile` with the `X-Admin-Token` header (read from the per-start file with curl stdin config, never typed into a command line): `Reconciler.run` asks CardCo `queryStatus("PAY-000001")`; the vendor's ledger holds the recorded charge: APPROVED. The reconciler applies RECONCILED_SUCCESS: UNKNOWN becomes SUCCEEDED, event `reconcile.resolved`, report `resolved` 1, `stillUnknown` 0.
5. Ledger check: the payment is SUCCEEDED and the vendor shows one charge, so `ledgerMismatches` is empty.
6. Contrast with `tok_card_timeout_001`: the vendor did NOT charge. The same sequence ends with the query answering "no record": NOT_PROCESSED, so RECONCILED_FAILURE: FAILED with `failureCode` `not_found_at_provider`; O3 is free again for another attempt. The client's view at step 2 was identical in both cases: that is the point of UNKNOWN.

### Worked example A2: failover decides on what the provider certainly did (advanced)

Setup: `bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay`, routing FAILOVER (candidates for CARD: `cardco`, then `zenpay`).

| Case | CardCo outcome | What the gateway does | Final state | Charges (cardco/zenpay) |
|---|---|---|---|---|
| CardCo DOWN, `tok_card_ok_001` | NOT_PROCESSED (`provider_down`) | publishes `payment.failover`, tries `zenpay`, which approves | 201 SUCCEEDED, provider `zenpay` | 0 / 1 |
| `tok_card_late_001` | UNKNOWN (`provider_timeout`) | NO failover, payment UNKNOWN | 202 UNKNOWN | 1 / 0 |
| `tok_card_decline_001` | DECLINED | final business answer, no failover | 201 DECLINED | see note / 0 |
| CardCo DOWN and ZenPay not enabled | NOT_PROCESSED | no second candidate | 201 FAILED with the vendor code | 0 / 0 |

PREDICTED, not measured (scenario S05-04 asserts the first two rows with its 15 assertions). Notes: SENT is applied once, before the first candidate (`FailoverTest.sentIsAppliedOnlyOnceEvenAfterAFailover`); the fee on the payment is the first candidate's, not recomputed for `zenpay` (documented simplification); in the third row CardCo's simulator DOES record the decline in its ledger (`record(request, false)`), so the CardCo figure is UNCERTAIN: whether the lab's `charges` statistic counts a declined entry is not asserted by S05-04 (it asserts only that zenpay has 0), so quote only the zenpay 0.

### Worked example A3: choosing between three designs for a slow listener (advanced)

Question: an analytics team wants to subscribe to every payment event, and its code takes 40 ms per call (a remote write). Analyse using the code.

1. In `PaymentEventBus`, `publish` runs listeners on the publisher's thread, so each of the roughly 3 to 6 events of a payment adds 40 ms (ILLUSTRATIVE: 120 to 240 ms per payment), inside the request, and on the UPI path inside the scheduler thread for the webhook events.
2. Option A (keep it synchronous): simplest, wrong for 40 ms.
3. Option B (bounded queue plus a worker): `publish` becomes an enqueue (microseconds); when the queue is full you must choose between dropping the event, blocking, or failing; the audit listener must NOT be moved this way, because dropping an audit event is a compliance problem. Ordering per payment needs one queue key per payment.
4. Option C (outbox): the event is persisted with the state change, a relay delivers at least once, the consumer dedupes by `eventId`. Durable, adds latency and a store.
5. Decision for this lab: B for analytics, A for audit and receipts. Measure with P-05 and the held-time experiment before and after. State what would change the decision: audit must be lossless (C), or the analytics call may fail often (B with a dead-letter policy).

## Part ST - Staff questions

### Q-51 What does the production payment store look like?

Analogy: the difference between writing in a notebook that you carry in your pocket and filing in a locked cabinet with a carbon copy.

Answer: a relational database (the ledger of record) with: a `payments` table (id, order, amount in minor units, currency, state, provider, version), an append-only `payment_events` table (the state history, the audit trail), an `idempotency_keys` table with a unique constraint on (merchant, scope, key) and the fingerprint and result, and an `outbox` table. The transitions run in one transaction: insert the key (the unique constraint is the atomic claim that replaces `putIfAbsent`), insert the payment CREATED, commit, THEN call the provider (never hold a database transaction across a vendor call), then update the state with optimistic concurrency (`WHERE version = ?`), which is the persistent form of `Payment.apply` being `synchronized`. The order guard becomes a partial unique index (one non-terminal or succeeded payment per order) rather than a JVM lock, which is what makes it hold across instances. A crash between the vendor call and the update leaves the payment PENDING; the reconciler resolves it by merchant reference, which is why that reference must be stable and written before the call.

Follow-up and trap: "Why not Redis for the keys?" Fast and fine for a cache, but the key must commit atomically with the payment; a separate store reintroduces the crash window. Trap: a distributed lock for the order guard with a TTL shorter than the vendor call.

Evidence: ADR-001, ADR-011, items 1 and 7, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

### Q-52 Multi-provider routing at scale: what changes?

Analogy: a switchboard operator who chooses which phone line to use and keeps a list of lines that are busy or crackling.

Answer: the lab's `RoutingStrategy` implementations (BY_METHOD, LOWEST_FEE, FAILOVER, behind `SwitchableRouting`) are pure functions of the request and the capabilities; they are stateless and testable (`RoutingStrategiesTest`, 14 tests). At scale routing gains inputs and state: measured success rate and latency per provider and per issuer bank (health-aware routing), cost including interchange and scheme fees rather than a flat percentage, per-provider rate limits and bulkheads, a circuit breaker whose OPEN state removes a provider from the candidate list, contract and compliance rules (a region, a currency, a card brand), and a canary share for a new provider. The safety rule does not change: fail over only when the previous attempt certainly did nothing (ADR-013), and keep the same merchant reference and idempotency semantics at each vendor so a retry at the same vendor cannot double charge. Routing decisions are logged with the reason, because "why did this payment go to provider B" is a support question.

Follow-up and trap: "What does lowest fee cost you?" It can send traffic to a provider with a worse approval rate; a declined payment costs more than a cheaper fee saves, so optimise expected net revenue, not fee. Trap: a breaker around charge that retries a timeout at another provider.

Evidence: `SwitchableRouting`, `RoutingStrategiesTest`, ADR-003, ADR-013, scenario S05-04, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 8.

### Q-53 Reconciliation with settlement files: what is the lab version, and what is the real one?

Analogy: checking your own diary of purchases (the ledger check) versus checking it against the monthly bank statement (settlement).

Answer: `Reconciler.ledgerMismatches` is the lab version: for every payment with a provider whose gateway state is money-moved (SUCCEEDED, PARTIALLY_REFUNDED, REFUNDED) or no-money (DECLINED, FAILED), it asks the vendor and lists `paymentId=... gateway=... vendor=...` where the two disagree on whether money moved. It is O(history) per run (one provider call per settled payment), and item 16 notes that a degraded vendor that answers UNKNOWN makes a false mismatch line. It also compares only the yes/no of money, not the amount, the refunds or the fees. The real version is a batch over the provider's settlement or payout report (a file or an API, per day): match by provider reference, compare amount, currency, fee and refunded total, classify each difference (missing at gateway, missing at provider, amount mismatch, duplicate), post adjusting entries to a ledger and raise a case for a human. It runs after cut-off, tolerates the provider's delay, and its output is an auditable report, not a log line.

Follow-up and trap: "Which one finds a charge that the gateway never recorded?" Only the settlement-driven pass; the payment-driven pass starts from payments the gateway knows. Trap: assuming the gateway's database is the truth; the money lives at the provider and the bank.

Evidence: `Reconciler.ledgerMismatches`, `ReconciliationTest`, items 4, 16, 17, ADR-012.

### Q-54 Idempotency and the order guard across instances: what breaks?

Analogy: two shop counters that each keep their own notebook of tickets: a customer can use the same ticket at both counters.

Answer: both are JVM-local. `IdempotencyRegistry` is a `ConcurrentHashMap` and `PaymentStore.orderLock` is a monitor per order id, so with two instances the same key can be FRESH on both and two requests for one order can pass both guards (item 1). Fixes by layer: the key claim becomes an insert against a unique constraint in a shared database (the insert is the atomic claim; a duplicate key violation is the "not fresh" answer and the waiter polls the row or the result); the order guard becomes a partial unique index (one active-or-succeeded payment per order) or an `UPDATE ... WHERE state IN (...)` compare-and-set on an order row, never a lock with a TTL, which can expire during a slow vendor call; the waiting of a duplicate becomes polling with a deadline (there is no shared future), or the duplicate returns 409 `request_in_progress` with a `Retry-After`. Sticky routing by key (same key goes to the same instance) reduces the race but does not replace the constraint, because instances fail and rebalance. Everything the lab guarantees by `synchronized` has to be re-argued with the database's isolation level.

Follow-up and trap: "Does a distributed lock (for example in a cache) solve it?" It narrows it but adds a failure mode: a lock holder paused longer than the TTL, then a second holder, then both proceed (fencing tokens or a constraint are needed). Trap: moving only the key registry to a shared store and keeping the in-JVM order guard.

Evidence: `IdempotencyRegistry`, `PaymentStore.orderLock`, `OrderGuardTest`, item 1, ADR-001, ADR-011.

### Q-55 Bulkheads, breakers and UNKNOWN: how do they fit together?

Analogy: watertight compartments in a ship (bulkheads), a fuse in the wall (breaker), and a log of "the lights flickered, cause unknown" (UNKNOWN).

Answer: they solve different problems and they interact. The bulkhead limits how much of the gateway one slow provider can use (permits per provider; when full, answer NOT_PROCESSED `provider_busy` instantly, which is safe to fail over because nothing was sent). The breaker stops sending calls to a provider that is failing (OPEN rejects instantly, again NOT_PROCESSED; HALF_OPEN probes with a few calls). UNKNOWN is what a call that was actually sent and not answered must become; it must not trip a breaker blindly nor trigger failover, and it creates reconciliation work. Design rules: classify before counting (a rejection by bulkhead or breaker is not a vendor failure and is not UNKNOWN); count timeouts against the breaker (they are a health signal) while still treating the payment as UNKNOWN; keep the order bulkhead (outside) then breaker then timeout guard (inside), and decide where metrics sit relative to them (Q-20). The lab has none of the first two (item 8, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 8 sketches a permit pool) and says Week 12 is where retries and breakers are built.

Follow-up and trap: "Does a breaker reduce double charges?" It reduces calls that will fail, it does not make a timeout safe to retry. Trap: a retry policy plus a breaker around a non-idempotent charge.

Evidence: `TimeoutGuardProvider`, `ProviderFactory`, item 8, ADR-006, ADR-013.

### Q-56 How do you strangle a coupled baseline safely?

Analogy: build the new bridge next to the old one, send a few cyclists over it, compare, then close the old bridge. Do not blow up the old one first.

Answer: the repository shows the seam. Both engines implement `PaymentFacade`; the controllers depend only on the facade; `payplay.engine=refactored|legacy` selects the engine at startup (legacy only with the lab flag, `StartupChecks`). `LegacyParityTest` drives both through the facade with expectations written in the test itself (nine happy-path cases and one case where they must differ: idempotency), so the new engine is judged against stated behaviour and not against the old code. A real strangler adds: traffic-splitting by merchant or percentage with shadow comparison (run both, return the old answer, log differences), a kill switch, comparison of side effects not only responses (what did each engine tell the provider), and a cut-over order by risk (reads first, then low-value payments, then the rest). The old defects are not copied: the parity test names where the behaviours MUST differ (no idempotency, timeout treated as failure).

Follow-up and trap: "What do you do about the old engine's data?" Migrate or dual-read; the lab's legacy engine is lab-only and never stores production data (ADR-015). Trap: calling it a migration when both engines can charge the same order and nothing decides which one wins.

Evidence: `PaymentFacade`, `LegacyParityTest`, `LegacyEngineTest` (4), `StartupChecks`, ADR-015, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

### Q-57 Defend the pattern density to a sceptical staff engineer.

Analogy: a toolbox built to teach every tool, versus the toolbox you take to fix one tap.

Answer: start by conceding what item 13 says: Builder, Template Method and a separate Factory would be over-engineering in a small real gateway. The defence is by purpose and by evidence, not by principle. Purpose: Week 05 teaches how each pattern behaves under failure (a timeout, a replay, a slow listener), so each one is applied where the lab can show its cost; a reader can remove any one and see which test or scenario fails. Evidence per pattern: Strategy and Registry are validated by the one-line provider addition (S05-01, `ExtensibilityTest`); Decorator by the order experiment (Q-20); State by the 80-cell table; Observer by its isolation test and by the slow-listener defect we document (item 11); the ADRs record the alternative that was rejected and the condition that would reverse each choice ([22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md)). What would change my mind: a measured cost (extra indirection in a debugging session, onboarding time) that outweighs the change-cost saving, or a team that never adds providers.

Follow-up and trap: "Show me one pattern you would delete first." Builder for `PaymentRequest` (a record with a handful of fields would do), then the separate state classes in favour of a table. Trap: claiming the patterns are justified by being patterns.

Evidence: item 13, ADR-003 to ADR-010, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), `ChangeCostCommand`.

### Q-58 Design a public payments API contract.

Analogy: the written terms on a bank counter. Everyone must read them the same way, today and next year.

Answer: contract items beyond the lab. (1) Authentication and authorisation per merchant: API keys or OAuth client credentials with scopes (create payment, refund, read), keys stored hashed, rotation with two active keys; the lab has NO merchant authentication (a defect not in the numbered list but stated in [12-SECURITY.md](12-SECURITY.md) 4.7, safe only on loopback). (2) Idempotency per merchant with a TTL and a documented fingerprint. (3) Money: integer minor units and an ISO 4217 currency; no floats. (4) Resource model: payments, refunds, events; a stable error body with machine codes; a request id echoed (`X-Request-Id`). (5) Pagination and filtering for lists (the lab's list is unbounded: it grows with history). (6) Webhooks to merchants (not only from providers): signed with a timestamp, retried with backoff, event ids, a replay API. (7) Rate limits per merchant with `429` and `Retry-After`. (8) Versioning and deprecation policy (Q-50). (9) TLS only, `Cache-Control: no-store` on payment responses (the lab sets it), no card data in URLs, logs or errors. (10) A sandbox with deterministic test instruments (the lab's token keywords are exactly that idea).

Follow-up and trap: "Where do raw card numbers go?" Nowhere near the gateway: tokenisation by a provider or a vault keeps the merchant out of PCI scope (Q-59). Trap: designing the API around the database tables.

Evidence: `PaymentController`, `ApiExceptionHandler`, [12-SECURITY.md](12-SECURITY.md) 4.7 and section 12.

### Q-59 Compliance posture: scope, tokens and keys.

Analogy: the less cash you hold, the smaller the safe you need and the fewer people you must trust with the key.

Answer: PCI DSS scope is about where card data lives, moves or is processed. The lab never sees a card number: the instrument is a fake token such as `tok_card_ok_001` (a UPI address or a wallet token for the other methods), `PaymentRequest` and `ProviderCharge` mask it (`toString` prints `***`), the mask is stored, and a card-number-shaped instrument is rejected and never echoed. That is the shape of the real answer: collect card data only in the provider's hosted fields or SDK, receive a token, and keep the merchant and the gateway out of scope as far as possible. If a gateway must handle card data, the scope covers networks, access control, logging, key management, quarterly scans and an annual assessment, which is a different cost class. Keys: separate secrets per provider, stored in a secrets manager or HSM, rotated on a schedule and on suspicion, with two active versions during rotation (the lab has one webhook secret and one admin token, generated per start, item 3 and 10), mTLS or provider IP controls on callbacks, and audit of every access. Do not say "the lab is PCI compliant"; say what it avoids and what a production system must add ([12-SECURITY.md](12-SECURITY.md) section 12).

Follow-up and trap: "Is a token sensitive?" A provider token is not a card number, but it is still a credential to charge (treat it as a secret in logs). Trap: logging request bodies for debugging in a system that receives card data.

Evidence: `ProviderChargeTest.toStringNeverShowsTheInstrument`, `InputHardeningTest.aCardNumberLikeInstrumentIsRejectedAndNeverEchoed`, items 3, 10, 14, [12-SECURITY.md](12-SECURITY.md).

### Q-60 Observability and SLOs for a payment gateway.

Analogy: the dashboard of a car: speed, fuel, warning lights, and a trip log you can read after something odd happened.

Answer: what the lab exposes (`GET /lab/stats`, flat or nested, `ServiceStats`): `requests` (total, byStatus, inFlight, maxInFlight), `webhooks` (applied, duplicate, ignored, rejected), `idempotency` replays, `providers.<name>` (calls, approved, declined, pending, notProcessed, unknown, charges, refunds, queries, from `ProviderMetrics`), `bus` (byType and listenerFailures) and payment counts by status; plus the per-payment event history and a request id on every response. SLIs worth defining for a gateway: payment success rate excluding business declines, the share of payments in UNKNOWN and the age of the oldest one (the leading indicator of ledger risk), latency of the charge path with and without the provider call, webhook acceptance rate and webhook-to-settlement delay, reconciliation lag and number of mismatches. SLOs follow, with an error budget; alerts page on symptoms (UNKNOWN age, success rate, queue of unreconciled payments) not on single counters. The lab has no latency histograms and no time series (counters only, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 2), so it cannot state any latency percentile; do not quote one.

Follow-up and trap: "Which counter would you alert on first?" Oldest UNKNOWN payment: it is where money and customer trust are at risk. Trap: a dashboard of averages, which hides the tail where timeouts live.

Evidence: `ServiceStats`, `ProviderMetrics`, `ServiceStatsTest` (4), `LabApiTest`, [11-PERFORMANCE.md](11-PERFORMANCE.md).

### Q-61 A provider outage, minute by minute.

Analogy: a power cut in a shop. First find out whether it is one room or the whole street, then decide what is safe to keep open.

Answer: use the outcome classes to triage. Minute 0 to 2 (detect): `providers.cardco.notProcessed` rises (vendor refuses connections: fast failures, nothing charged) OR `providers.cardco.unknown` rises (timeouts: the dangerous kind, charges may exist). The two need different actions. Minute 2 to 5 (contain): for NOT_PROCESSED with a second provider, failover is already automatic when the routing is FAILOVER (S05-04), and the signal to watch is `bus.byType.payment.failover`; without a second provider the payments fail fast and honestly (201 FAILED), so tell merchants not to retry in a loop (INC-03). For UNKNOWN, stop sending new charges to that provider if you can (a breaker, a routing change to BY_METHOD with the provider removed), and do not fail over the in-flight ones. Minute 5 to 30 (communicate): say what is certain (which orders are FAILED, which are UNKNOWN) and what is not. Recovery: when the provider is back, run reconciliation to resolve UNKNOWN payments by merchant reference, then compare settlement totals; refund true duplicates, if any. Afterwards: blameless review, add the missing breaker or bulkhead, and decide the retry contract. Missing in the lab: automatic detection, a breaker, scheduled reconciliation (items 4 and 8); the runbook reaches these by commands only.

Follow-up and trap: "Customers click again during the outage: what protects them?" The order guard (409 `payment_in_progress` for UNKNOWN or PENDING payments) and the idempotency key; both only for as long as the memory lasts (item 1). Trap: failing over a timeout.

Evidence: scenarios S05-04 and S05-05, `FailoverTest`, `ReconciliationTest`, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-03 and INC-04.

### Q-62 How do you talk about results you have not measured?

Analogy: a weather forecast says "70 percent chance of rain", not "it rained", and a good forecaster later says how right the forecast was.

Answer: this whole lab was GENERATED and NOT EXECUTED, so the honest vocabulary is part of the lesson: MEASURED (a run happened and the output is attached), PREDICTED (derived from the code and the design, with the reasoning and the way it could be wrong), ESTIMATE (a rough size from assumptions), ILLUSTRATIVE (made-up numbers to show a formula, never to be quoted as results), ASSUMPTION (an input you chose), UNVERIFIED (depends on a library or JDK behaviour not checked). In an interview: state the claim, label it, give the check that would confirm it, say what you would do if it fails. For example: "I predict a duplicate burst of 20 requests yields one payment and nineteen replays; I would verify with `DuplicatesCommand` and read `GET /lab/stats`; if the vendor charges exceed one, the claim step is broken and I would look at `IdempotencyRegistry.claim` first." The verification plan of this lab is [17-VERIFICATION.md](17-VERIFICATION.md): check IDs C-01 to C-20, the test counts to recount, the numbered defects. Never turn a prediction into a result by repeating it often.

Follow-up and trap: "How do you handle a result that contradicts your prediction?" Record it, find which assumption failed, and correct the document rather than the observation. Trap: tuning a benchmark until it agrees with the story.

Evidence: [17-VERIFICATION.md](17-VERIFICATION.md), `GENERATION_BRIEF.md` section 6 (check IDs), `DuplicatesCommand`.

### Worked example ST1: the first hour of a UNKNOWN pile-up (staff)

Situation (ILLUSTRATIVE, fictional shop): card payments through CardCo; the gateway's timeout is 800 ms; at 14:00 CardCo's latency rises and a fraction of calls answer after 1.5 s (the `late` behaviour: charges recorded, answer late).

1. 14:02: `providers.cardco.unknown` is climbing and `payments.byStatus.UNKNOWN` follows; `notProcessed` is flat. Reading: not an outage but latency; money may have moved for each UNKNOWN. Failover is NOT applicable, and the gateway correctly does not do it.
2. 14:05: customers retry with new keys. The order guard answers 409 `payment_in_progress` for each order that has a UNKNOWN payment; the same keys replay the UNKNOWN payment. So the damage is limited to customers seeing "processing" instead of double charges.
3. 14:10: decision: do not raise the timeout in the middle of the incident without reasoning. A higher timeout would convert some UNKNOWNs to approvals, but would hold more request threads (Little's law: in-flight = rate x hold time) and might exhaust the pool; a bulkhead would be the real answer (item 8). Choose to keep 800 ms, and run reconciliation (`POST /api/v1/admin/reconcile`).
4. 14:12: the report shows `resolved` n and `stillUnknown` m. The provider still answers slowly to status queries too, so some queries are UNKNOWN again and stay unresolved: not a failure of the job, the rule is "a failed query proves nothing".
5. 14:30: repeat reconciliation; stop when `stillUnknown` is 0 or the provider's settlement file takes over (Q-53). Tell merchants which orders are SUCCEEDED, which FAILED (`not_found_at_provider`), which still unresolved.
6. After the incident: add an UNKNOWN-age alert, a scheduled reconciliation with backoff (item 4), a per-provider bulkhead and breaker (item 8), and a retry contract for merchants.

### Worked example ST2: a design review of "just add a retry on timeout" (staff)

Proposal: wrap `PaymentProvider.charge` in a retry (3 attempts, 200 ms backoff) to reduce timeouts.

1. Where would it sit? Inside the guard (so each attempt gets its own deadline) or outside (so the three attempts share one)? Inside: total wait up to 3 x 800 ms plus backoff, the request thread held about 2.6 s per payment in the worst case (ILLUSTRATIVE). Outside: attempts after the first have almost no time left.
2. Is the call idempotent at the vendor? CardCo and UpiNet dedupe by merchant reference (the payment id), so a retry of the same reference cannot create a second charge there. Walletly does not dedupe by reference (see `ProviderContractTest` notes), so a retry could double charge: the retry would have to be per-provider capability, not a global default.
3. Which outcomes may be retried? NOT_PROCESSED yes (nothing happened), DECLINED no (a final answer), UNKNOWN only against a vendor that is idempotent by reference AND after the attempt was cancelled. `late` shows why even that is subtle: the first attempt's charge exists, the retry must return the recorded result, which CardCo's `recordChargeOnce` does.
4. What else changes? The metrics (three calls per payment), the breaker (a retry storm is amplification during an outage), the held-thread cost, the tests (the `late` and `timeout` keywords need new expectations).
5. Decision: not now. First add the per-provider bulkhead and the breaker (Week 12), mark capability `idempotentByReference`, and only then allow one bounded retry on UNKNOWN for providers that declare it. The review records "retry is a capability, not a decorator that can be dropped around everything".

### Worked example ST3: explaining the project to a hiring panel in five minutes (staff)

A model outline with the facts you need and the honest limits.

1. Problem (30 s): a payment gateway must charge once, survive a provider that is slow, down or lying, and stay easy to extend. PayPlay is a single-JVM lab with simulated providers CardCo, UpiNet, Walletly and ZenPay.
2. Design in three sentences (60 s): a core that depends only on ports; an adapter per provider on a Template Method skeleton, wrapped by a timeout guard and a metrics decorator; an explicit payment state machine with UNKNOWN, reconciled against the provider by merchant reference. Idempotency key plus an order guard prevent duplicates.
3. Three decisions and their costs (90 s): failover only on NOT_PROCESSED (cost: some payments go UNKNOWN instead of being rescued); synchronous observer bus (cost: a slow listener slows a payment; item 11); in-memory state (cost: a restart forgets everything; item 1).
4. Evidence you can and cannot give (60 s): 437 declared tests, 12 scenarios and 20 checks were written, and none was executed here; every number is PREDICTED until the verification on the Mac. The architecture rule is enforced by a plain JUnit test; the extension claim is measured by file counts, not hours.
5. What you would do next (60 s): a durable store with a unique constraint for keys and an order guard, a bulkhead and breaker per provider, scheduled reconciliation with settlement files, per-merchant authentication, a timestamped webhook signature.
6. Expected hostile question and answer (30 s): "Is this over-engineered?" Yes for a small gateway, and item 13 says so; the density is the teaching device and each pattern has an ADR with the alternative and the reversal condition.

## Part C - Closing self-test

Cover the answers and try to say them aloud. Each line names the question that has the answer.

| Prompt | Where |
|---|---|
| Why is a decline a 201? | Q-15 |
| What are the five provider outcomes and which one allows failover? | Q-25 |
| Why did the order guard need a lock around check-and-create, and why not around the charge? | Q-26, Q-30 |
| What does UNKNOWN protect the customer from? | Q-11, Q-28 |
| What does the HMAC cover, and what does it not cover? | Q-12, Q-44 |
| Why can a webhook be answered 200 with `ignored`? | Q-29 |
| What is wrong with a virtual-thread guard and no bulkhead? | Q-46, Q-55 |
| What does `waitMs` cost? | Q-31, Q-48 |
| How would you make the idempotency key survive two instances? | Q-54 |
| Name three things the lab does not do that a real gateway must. | Q-51, Q-58, Q-59 |
| How do you describe an unmeasured number? | Q-62 |

Count check for the author: the index of section 2 lists 62 questions (Q-01 to Q-62); the worked examples are B1 to B3, I1 to I3, A1 to A3 and ST1 to ST3.
