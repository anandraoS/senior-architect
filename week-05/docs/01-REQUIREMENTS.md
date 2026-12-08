# 01 - Requirements (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. Requirements describe intended behaviour read from the generated code; nothing here was observed at run time. Labels: PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION, UNVERIFIED. Evidence columns say where evidence will be recorded, not that it exists:
every evidence cell in this file is "pending: run on the Mac".

Navigation: [README](../README.md) | [02 Setup](02-SETUP.md) | [03 Architecture](03-ARCHITECTURE.md) | [04 Concepts](04-CONCEPTS.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [17 Verification](17-VERIFICATION.md) | [ADR index](adr/README.md) |
repository files: [ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [SCENARIO_COVERAGE (repository)](../../00-foundation/SCENARIO_COVERAGE.md), [SCENARIO_COVERAGE (week)](../SCENARIO_COVERAGE.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)

Identifier scheme used in this file:

| Prefix | Meaning | Range |
|---|---|---|
| UC-nn | Use case | UC-01 .. UC-16 |
| FR-nn | Functional requirement | FR-01 .. FR-40 |
| NFR-nn | Non-functional requirement | NFR-01 .. NFR-14 |
| INV-NAME | Invariant (must hold for every committed state of the in-memory model, tested or asserted); named, not numbered | 12 invariants, section 6 |
| AC-nn | Acceptance criterion (a pass/fail statement) | AC-01 .. AC-24 |
| AS-nn | Assumption | AS-01 .. AS-12 |
| S05-nn | Scenario | S05-01 .. S05-12 |
| C-nn | Verification check, defined in [17 section 4](17-VERIFICATION.md) | C-01 .. C-20 |

Source paths below are written with a short prefix: everything is under `src/main/java/com/senior/payplay/`, so `core/PaymentService.java` means `src/main/java/com/senior/payplay/core/PaymentService.java`; `scripts/`, `scenarios/` and `src/main/resources/application.properties` are written in full.
Test classes are written by simple name; they live under `src/test/java/com/senior/payplay/` in the package folder that mirrors the class under test (`domain`, `domain/state`, `idempotency`, `observer`, `core`, `port`, `provider`, `provider/decorator`, `provider/fee`, `provider/routing`, `provider/vendor`, `legacy`, `lab`, `api`, `config`).
"Known defect N" means "[17 section 8](17-VERIFICATION.md) item N" (the numbered list reproduced from the generation brief).

## 1. Business context and purpose

PayPlay is the payment gateway of a fictional online shop. A shopper pays an order (O1 = INR 999.00, O2 = INR 2500.00, O3 = INR 49.50) with a simulated card, UPI address or wallet; the merchant asks for a full or partial refund. The gateway sits between the shop and four invented payment providers
(CardCo, UpiNet, Walletly and the optional ZenPay) whose APIs deliberately disagree with each other. The system must:

- charge once for a request however often the shopper's browser, a proxy or a script repeats it, and never let one order be paid twice;
- keep an honest account of every payment as a state machine (CREATED, PENDING, SUCCEEDED, DECLINED, FAILED, UNKNOWN, PARTIALLY_REFUNDED, REFUNDED) where an unclear outcome is its own state (UNKNOWN), never a guessed FAILED;
- fail fast when a provider certainly did nothing, fail over to another provider only in that case, and never fail over after an unknown outcome (a second provider could charge twice);
- resolve unknown and stuck payments afterwards by asking the provider's own ledger (reconciliation), and report disagreements between the two ledgers;
- turn an asynchronous confirmation (UPI) into either a pending resource plus a signed callback, or a bounded synchronous wait the caller chooses (`waitMs`), without trusting an unsigned callback;
- refuse every bad request with a stable status and error code and a body without internals (no class name, no stack trace, no instrument);
- let a new provider be added by writing one adapter and one blueprint, with no change to the orchestration (open for extension, closed for modification) and let the learner SEE that by comparing a coupled if/else baseline (the legacy engine) with the pattern-based engine (the refactored engine) on the same requests;
- stay observable for the learner (lab statistics, vendor ledgers, audit trail) while keeping lab-only controls off by default.

The week is a study of object-oriented design under real failure: SOLID and GRASP, the patterns Strategy, Factory, Adapter, Template Method, Decorator, Observer, Builder and State, dependency inversion enforced by a test, and the payment problems of idempotency, timeouts and reconciliation. It is not a study of card networks.
Business purpose of the engineering: protect correctness of money first (one charge, honest state), then protect the customer's experience (fast failure, bounded waits, safe retries), then make change cheap (the cost of adding a provider), and prove each claim with a test or a scenario instead of folklore.
Every provider, card, UPI address, wallet and order is invented; there is no external system, no personal data, no real card number and no secret in any file. The "tokens" in the fixture (`tok_card_ok_001`) are fictional test constants, not credentials.

## 2. Actors

| Actor | Kind | Goal | Interface |
|---|---|---|---|
| Shopper (through the shop's backend) | Untrusted client | Pay an order, read the payment, possibly retry | `POST /api/v1/payments`, `GET /api/v1/payments/{id}`, `GET /api/v1/payments?orderId=`, `GET /api/v1/payments/{id}/events` |
| Merchant (back office) | Semi-trusted client | Refund a paid order fully or partly, list the enabled providers | `POST /api/v1/payments/{id}/refunds`, `GET /api/v1/providers` |
| Payment provider (simulated) | External system, SIMULATED inside the JVM | Confirm an asynchronous payment by a signed callback | `POST /webhooks/{provider}` with `X-Provider-Signature` |
| Operator (reconciler) | Trusted human holding the per-start admin token | Resolve UNKNOWN and PENDING payments, find ledger disagreements | `POST /api/v1/admin/reconcile` with `X-Admin-Token` |
| Lab operator (the learner) | Trusted human on the same machine | Start engines and provider sets, break and heal providers, compare engines, read statistics | `scripts/*.sh`, `/lab/*`, the lab tool `Cli`, `curl` |
| Lab tool | Program | Release concurrent duplicates, send signed callbacks, time a confirmation, measure the cost of a change | `Cli` commands `duplicates`, `webhook`, `timeline`, `changecost` (loopback only) |
| Provider simulators | Supporting system, SIMULATED by `provider/vendor/*` | Answer with their own vocabulary, failures and delays | in-process objects; no socket |
| Real card network, bank, PSP, 3-D Secure, fraud engine | None | Not used | not applicable (everything is `127.0.0.1` and in memory) |

Trust boundaries and abuse cases are in [12 Security](12-SECURITY.md).

## 3. Use cases

| ID | Use case | Actor | Main flow | Alternative and failure flows |
|---|---|---|---|---|
| UC-01 | Pay with a card | Shopper | `POST /api/v1/payments` with `Idempotency-Key`, method `CARD`; routed to a card provider; 201 `SUCCEEDED` | 201 `DECLINED` (`insufficient_funds`), 201 `FAILED` (provider down), 202 `UNKNOWN` (timeout), 400 / 404 / 409 / 422 validation and guard errors |
| UC-02 | Pay with UPI (asynchronous provider) | Shopper | 202 `PENDING`, a signed callback follows within about 200 to 1500 ms, the payment becomes `SUCCEEDED` or `DECLINED`; with `waitMs` the request waits for the final state | 202 stays `PENDING` after the wait; `never001@payplay` never calls back (reconciliation resolves it) |
| UC-03 | Pay with a wallet | Shopper | method `WALLET`; routed to `walletly` (not idempotent at the vendor, so the gateway's own idempotency matters) | `wal_low_` declined, `wal_timeout_` and `wal_late_` unknown, `wal_error_` failed |
| UC-04 | Repeat a payment request | Shopper, proxy, script | Same key and same body: 200 with `Idempotent-Replay: true`, the same payment, no second charge | Same key with another body: 422 `idempotency_key_reused`; a different key for an already paid order: 409 `order_already_paid`; a duplicate that waits too long: 503 `request_in_progress` |
| UC-05 | Read a payment, its history, an order's payments | Shopper, merchant | `GET .../payments/{id}`, `.../events` (state changes with sequence numbers), `?orderId=` | 400 `invalid_payment_id` / `invalid_order_id`, 404 `payment_not_found` / `unknown_order` |
| UC-06 | Refund fully or partly | Merchant | `POST .../refunds` with a key, amount and reason; 201 and the payment becomes `PARTIALLY_REFUNDED` or `REFUNDED` | 400 `invalid_refund_amount`, 409 `invalid_refund_state`, 422 `refund_exceeds_captured`, 422 `refund_declined`, 502 `provider_unavailable`; replay 200 |
| UC-07 | Receive a provider callback | Provider (simulated) | `POST /webhooks/{provider}` signed with HMAC-SHA256; 200 `applied` | 200 `duplicate`, 200 `ignored` (`already_applied`, `illegal_transition`, `provider_mismatch`), 401 `webhook_signature_invalid`, 400 `invalid_webhook`, 404 `unknown_provider` / `payment_not_found` |
| UC-08 | Resolve an unknown outcome | Operator | `POST /api/v1/admin/reconcile`; each PENDING or UNKNOWN payment asks its provider and moves to SUCCEEDED, DECLINED or FAILED; the report lists `ledgerMismatches` | 401 `unauthorized`, 503 `admin_disabled`; a provider that cannot answer leaves the payment unchanged (`stillUnknown`) |
| UC-09 | Add a provider | Maintainer, lab operator | One adapter and one blueprint class; `start.sh --providers cardco,upinet,walletly,zenpay`; `GET /api/v1/providers` lists four; a payment with `"provider":"zenpay"` succeeds | `zenpay` hint without enabling it: 400 `unsupported_provider`; `changecost` shows no provider name and no vendor import in `core` |
| UC-10 | Switch the routing strategy | Lab operator | `POST /lab/config?routing=BY_METHOD\|FAILOVER\|LOWEST_FEE` or `start.sh --routing`; the next payment uses the new strategy | 400 `invalid_request` for another value; a provider hint wins in every mode |
| UC-11 | Fail over | Shopper (indirectly) | Primary provider certainly did nothing (NOT_PROCESSED): the next capable provider is tried; `payment.failover` is published | UNKNOWN is never failed over; DECLINED is final; a single candidate means no failover |
| UC-12 | Break and heal a provider | Lab operator | `POST /lab/vendors/{name}/mode?mode=DOWN\|SLOW[&delayMs=N]`, `POST /lab/vendors/reset` | 404 `unknown_provider`, 400 `invalid_request`; `/lab/**` is 404 without lab mode |
| UC-13 | Compare the coupled baseline with the refactor | Lab operator | `start.sh --engine legacy --lab`; the same requests expose double charges, timeout-as-failure, cumulative over-refund and a blocking UPI poll | the legacy engine is refused without lab mode |
| UC-14 | Observe and reset | Lab operator | `GET /lab/stats`, `POST /lab/stats/reset`, `POST /lab/reset`, `GET /lab/config`, `GET /lab/vendors`, `POST /lab/listeners/faulty` | 404 `not_found` when lab mode is off |
| UC-15 | Check that every pattern has code and a test | Maintainer | `GET /lab/patterns` (11 groups, every class `exists:true`), `ArchitectureRulesTest` (dependency direction) | a missing class shows `exists:false`; a forbidden import fails the test |
| UC-16 | Check health and stop | Lab operator | `health.sh`, `stop.sh`, `reset.sh --yes` | `health.sh` exit 1 when started but not UP, 2 when nothing runs |

## 4. Functional requirements

| ID | Requirement |
|---|---|
| FR-01 | The fixture is deterministic: orders O1 = 99900, O2 = 250000, O3 = 4950 minor units, all INR (`OrderCatalog`); no payments at start; payment ids `PAY-` plus six digits in creation order from 1, refund ids `RFD-` plus six digits, receipts `RCT-` plus the payment number; `POST /lab/reset` and a restart re-create exactly this |
| FR-02 | Money is a `long` in minor units, INR only; a valid amount is 1..10000000; the amount of a payment must equal the order total (422 `amount_mismatch`); a currency other than `INR` is 400 `invalid_currency` |
| FR-03 | `POST /api/v1/payments` requires the header `Idempotency-Key` matching `^[A-Za-z0-9._-]{8,64}$` (400 `invalid_idempotency_key`), optional query `waitMs` 0..5000 (400 `invalid_wait`) and a JSON body with `orderId`, `amount` (integer), `currency`, `method`, `instrument` and optionally `provider`; the answer is a `PaymentView` |
| FR-04 | Status of the answer: 201 when the payment was created and is final (SUCCEEDED, DECLINED, FAILED), 202 when created and not final (PENDING, UNKNOWN), 200 for a replay with `Idempotent-Replay: true`; `Location: /api/v1/payments/{id}` on 201 and 202; a DECLINED payment is still 201 |
| FR-05 | Order of checks for a payment: (1) web layer (size and length, media type, JSON, key, `waitMs`); (2) validation without side effects: order exists (404 `unknown_order`), currency, amount range, amount equals total, method known (400 `unsupported_method`), instrument valid for the method (400 `invalid_instrument`), provider hint registered (400 `unsupported_provider`) and capable (422 `provider_not_capable`), at least one routing candidate (422 `no_provider_for_method`); (3) idempotency claim; (4) order guard; (5) create; (6) route and charge outside the lock; (7) complete the claim |
| FR-06 | Instrument grammar and masks: card `^tok_card_(ok\|decline\|slow\|timeout\|late\|error)_[0-9]{3}$`, UPI `^(ok\|slow\|fail\|never)[0-9]{3}@payplay$`, wallet `^wal_(ok\|low\|timeout\|late\|error)_[0-9]{3}$`; masks `***001` (card, wallet) and `***001@payplay` (UPI); the instrument is never echoed in any response or log; a 16-digit number is `invalid_instrument` |
| FR-07 | Payment states and the transition table of the generation brief (19 accepted cells of 80, every other pair throws `IllegalTransitionException`, 409 `illegal_transition`); DECLINED, FAILED and REFUNDED are terminal; `GET .../events` lists every state change with `seq` from 1 (the initial CREATED is not an event) |
| FR-08 | Idempotency of creation: the claim is atomic per (scope `pay`, key); fingerprint = SHA-256 hex of `orderId\|amount\|currency\|method\|instrument\|providerHint`; same fingerprint waits at most `payplay.idempotency.wait-ms` (default 3000) for the first request and answers as a replay (200); another fingerprint is 422 `idempotency_key_reused`; a wait that times out is 503 `request_in_progress`; errors are never stored, so a key whose request failed validation or the order guard may be retried (`idempotency_abandoned` releases waiters with 409) |
| FR-09 | Order guard under a per-order lock: another payment of the order SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED gives 409 `order_already_paid`; another payment CREATED, PENDING or UNKNOWN gives 409 `payment_in_progress`; DECLINED and FAILED earlier payments do not block a new attempt; the provider call happens OUTSIDE the lock |
| FR-10 | Routing: `BY_METHOD` (default) one candidate, the first capable provider ascending by name; `FAILOVER` every capable provider ascending by name; `LOWEST_FEE` the capable provider with the lowest `feeFor(amount)` (ties by name); a provider hint routes to that provider alone in every mode; switchable at run time in lab mode, `PaymentView.fee` is the first candidate's fee at creation |
| FR-11 | Fees (Strategy, integer arithmetic, rounded down): cardco `PercentFee(200)` text "2.00 percent of the amount", walletly `PercentFee(100)`, upinet `FlatFee(0)`, zenpay `FlatFee(1000)` text "flat 1000 minor units"; for O1 the card fees are 1998 (cardco) and 1000 (zenpay), wallet 999, UPI 0 |
| FR-12 | Provider outcomes: APPROVED moves money, DECLINED is a definitive no (failure code kept), ACCEPTED_PENDING means an asynchronous confirmation will come, NOT_PROCESSED means the provider certainly did nothing, UNKNOWN is ambiguous (timeout); each outcome maps to one trigger (`PROVIDER_SUCCESS`, `PROVIDER_DECLINE`, stay PENDING, `PROVIDER_FAILURE` or the next candidate, `PROVIDER_TIMEOUT`) |
| FR-13 | Fail-over rule: only NOT_PROCESSED allows the next candidate (event `payment.failover` is published); UNKNOWN never does; DECLINED never does; with no further candidate NOT_PROCESSED becomes `PROVIDER_FAILURE` with the provider's code as `failureCode` |
| FR-14 | Provider simulators (each with its own class, vocabulary and failure style): `cardco` and `zenpay` idempotent by merchant reference, `walletly` NOT idempotent (two calls charge twice), `upinet` asynchronous (collect answers ACCEPTED_PENDING, confirmation by callback after 200 ms for `ok` and `fail`, 1500 ms for `slow`, never for `never`); card `late` records then answers after 1500 ms, `timeout` sleeps 5000 ms and records nothing; vendor mode DOWN throws the vendor's connection exception (NOT_PROCESSED `provider_down`), SLOW delays every call |
| FR-15 | Decorators: every provider is `Metered(TimeoutGuard(adapter))`; the guard waits `payplay.provider.timeout-ms` (default 800, range 1..10000) on a virtual-thread executor, cancels with an interrupt and answers UNKNOWN `provider_timeout` for charge, refund and status query alike; the metrics decorator counts calls and outcomes per provider |
| FR-16 | Adapters (Template Method): `AbstractProviderAdapter` has a final `charge` running validate, toVendorRequest, callVendor, translate, afterTranslate with hooks; each adapter implements only its vendor-specific hooks and translation (CardCo codes `00` and `51`, UpiNet status strings, Walletly exceptions, ZenPay result objects); a vendor "down" exception becomes NOT_PROCESSED |
| FR-17 | Refund: id format (400 `invalid_payment_id`), payment exists (404), amount integer at least 1 (400 `invalid_refund_amount`), reason 1..100 characters (400 `invalid_request`), key header; idempotency scope `refund` with fingerprint of `paymentId\|amount\|reason`; status must be SUCCEEDED or PARTIALLY_REFUNDED (409 `invalid_refund_state`); amount at most the refundable remainder (422 `refund_exceeds_captured`); the provider refund is idempotent by refund reference; APPROVED records the refund (`REFUND_PARTIAL`, or `REFUND_FULL` when the total reaches the amount), DECLINED is 422 `refund_declined`, any other outcome 502 `provider_unavailable` with nothing recorded and the claim abandoned |
| FR-18 | Refunds of one payment are serialized by a per-payment lock around the status check and the provider call (known defect 18); the sum of refunds never exceeds the captured amount |
| FR-19 | Webhook processing in this order: provider not enabled 404 `unknown_provider`; signature missing or wrong 401 `webhook_signature_invalid`; body not exactly `eventId`, `merchantRef`, `event` (strings; ids matching their regexes; `event` one of `payment.succeeded`, `payment.declined`, `payment.failed`) 400 `invalid_webhook`; payment unknown 404 `payment_not_found`; event id already seen for the provider 200 `duplicate`; payment's provider differs 200 `ignored` `provider_mismatch`; already in the target status 200 `ignored` `already_applied`; state does not accept the trigger 200 `ignored` `illegal_transition`; otherwise 200 `applied`; the event id is remembered only after a valid, verified webhook |
| FR-20 | Signature: lower-case hex HMAC-SHA256 of the raw body with the webhook secret in `X-Provider-Signature`, compared in constant time; the in-process UPI emitter signs with the same secret and the same code path as a real callback; the lab `Cli` reads the secret only from a file |
| FR-21 | Reconciliation (`POST /api/v1/admin/reconcile`): examines PENDING and UNKNOWN payments at least `payplay.reconcile.min-age-ms` old (default 0); APPROVED gives `RECONCILED_SUCCESS` (reason `vendor_approved`), DECLINED gives `RECONCILED_DECLINE` (`vendor_declined`), NOT_PROCESSED gives `RECONCILED_FAILURE` with `failureCode` and reason `not_found_at_provider`, ACCEPTED_PENDING and UNKNOWN leave the payment unchanged (`stillUnknown`); each resolution publishes `reconcile.resolved`; the report has `examined`, `resolved`, `stillUnknown`, `items`, `ledgerMismatches` |
| FR-22 | `ledgerMismatches` lists one line `paymentId=PAY-000001 gateway=FAILED vendor=APPROVED` for every payment with a provider where the gateway and the vendor disagree on whether money moved; an empty list means the ledgers agree (known defect 16 describes the false line for a degraded vendor) |
| FR-23 | Admin authentication: `X-Admin-Token` compared in constant time after SHA-256 of both sides; no configured token gives 503 `admin_disabled` (never an open endpoint); missing or wrong gives 401 `unauthorized`; the token is at least 16 characters when set |
| FR-24 | Observer: `PaymentEventBus` is synchronous, delivers in subscription order (audit, receipt, counter, faulty), catches and counts listener exceptions (`bus.listenerFailures`) and never lets them reach the payment; event types `payment.created`, `payment.state_changed`, `payment.failover`, `refund.completed`, `webhook.applied`, `webhook.duplicate`, `webhook.ignored`, `reconcile.resolved` |
| FR-25 | Receipts: exactly one receipt `RCT-<payment number>` per payment, issued on the first `payment.state_changed` to SUCCEEDED, whether the transition came from the provider reply, a webhook, a reconciliation or a duplicate event |
| FR-26 | Builder: `PaymentRequest.builder()` and `ProviderCharge.builder()` build immutable values and validate in `build()` (non-null, amount range) |
| FR-27 | Dependency rules enforced by `ArchitectureRulesTest` (it reads `src/main/java` text): `domain` and `domain.state` import nothing from other PayPlay packages except each other; `core` imports nothing from `provider.vendor`, `legacy`, `api`, `config`, `lab`; `port` imports only `domain` and `provider.fee`; `provider.vendor` imports nothing from `core`, `api`, `legacy`; `api` imports nothing from `provider.vendor` or `legacy` |
| FR-28 | Legacy engine (`payplay.engine=legacy`, lab only): one coupled class implementing `PaymentFacade` with nested if/else per method, no idempotency (a fresh merchant reference `LEG-<n>` per request), no amount check, no order guard, a timeout treated as FAILED, no UNKNOWN state, no routing, status as an overwritten string, per-call refund check only, blocking UPI poll (every 50 ms, at most 2500 ms), `webhook` 404, `reconcile` empty report; the same JSON shapes so the same tests and scenarios drive both engines (known defect 6) |
| FR-29 | Strict request reading: `Content-Type` exactly `application/json` with optional UTF-8 charset (415 `unsupported_media_type`); no `Content-Length` is 411 `length_required`; above 4096 bytes is 413 `payload_too_large` (decided from the header before any token or JSON check); malformed JSON, trailing tokens and duplicate keys are 400 `malformed_json`; a wrong shape, wrong type, missing or unknown property is 400 `invalid_request` |
| FR-30 | Every failure has the body `{"status","error","message"}` with a code from the documented set; unknown path 404 `not_found`, wrong method 405 `method_not_allowed`; an unexpected exception is 500 `internal_error` with a generic message and the stack trace only in the log together with the request id; no internals in any body (known defect 15 lists the container-level exceptions) |
| FR-31 | Every `/api/v1` response carries `X-Request-Id` (an incoming value of 1-64 characters `[A-Za-z0-9_-]` is echoed, otherwise a UUID) and `Cache-Control: no-store`; the no-store header also covers `/webhooks` responses (`NoStoreFilter`, `InputHardeningTest#everyApiAndWebhookResponseIsNoStore`; the brief names only `/api/v1`); filter order request id, stats, body limit |
| FR-32 | `GET /api/v1/providers` lists only the enabled providers ascending by name with `methods` ascending and the fee description (the factory and registry made visible) |
| FR-33 | Lab endpoints exist only with `payplay.lab.enabled=true`: `GET /lab/stats` (JSON, `?format=flat`, `?format=json`; another value 400), `POST /lab/stats/reset`, `POST /lab/reset` (200 `{"status":"reset","orders":3}`), `GET` and `POST /lab/config` (only `routing`), `GET /lab/vendors`, `POST /lab/vendors/{name}/mode`, `POST /lab/vendors/reset`, `POST /lab/listeners/faulty`, `GET /lab/patterns`; otherwise every method on `/lab/**` is 404 `not_found` |
| FR-34 | `/lab/stats` has `engine`, `routing`, `providersEnabled`, `payments` (`total`, `byStatus` with all eight statuses), `idempotency` (`replays`, `entries`), `bus` (`listeners`, `listenerFailures`, `byType`), `providers` (per-provider counters), `webhooks` (`applied`, `duplicate`, `ignored`, `rejected`), `receipts` (`issued`), `requests` (`total`, `byStatus`, `inFlight`, `maxInFlight`) |
| FR-35 | `GET /lab/patterns` lists 11 pattern groups (Strategy, Factory, Adapter, Decorator, Observer, Builder, State, Template Method, Dependency Inversion, SOLID, GRASP) with the fully qualified class names and `exists` per class (checked with `Class.forName`, check C-20) |
| FR-36 | Startup checks (`StartupChecks`) refuse to start with an `IllegalStateException` that names the property and never contains a secret: blank or short (under 16) webhook secret, admin token set but shorter than 16, unknown engine or routing, `engine=legacy` without lab mode, empty, unknown or repeated provider names, values out of range, a non-loopback `server.address` |
| FR-37 | Lab tool `Cli`: four commands with `key=value` output ending in `result=done`; exit 0 when the tool ran (even when the gateway answered an error status), 2 for a usage error, 3 when a request could not be made; `--base` must be an origin on `127.0.0.1` or `localhost`; the webhook secret only via `--secret-file` (or `--bad-signature`), never as a value |
| FR-38 | Scripts: `lib`, `build`, `start`, `stop`, `health`, `seed`, `test`, `run-scenario`, `tool`, `reset`; bash 3.2; bounded waits; no `sudo`; new secrets at every start into files with mode 600; the JVM starts with a cleaned environment; `reset.sh` needs `--yes`; scenarios that restart the application restore the default (`start.sh --lab`) in their exit trap |
| FR-39 | The two engines share one seam: `PaymentFacade` (`pay`, `get`, `forOrder`, `events`, `refund`, `webhook`, `reconcile`, `providers`, `reset`); the web layer depends only on it; `payplay.engine` selects the implementation by configuration |
| FR-40 | `GET /actuator/health` answers `{"status":"UP"}` without details; only `health` is exposed |

## 5. Non-functional requirements

| ID | Requirement | How it is met |
|---|---|---|
| NFR-01 | Loopback only: the single listener is bound to `127.0.0.1` | `server.address=127.0.0.1` and the startup check that refuses a non-loopback address; ADR-016 |
| NFR-02 | Secure defaults | Lab mode off (404 for `/lab/**`), admin endpoint 503 while no token, strict request reader, body limit before token checks, no internals in bodies, actuator `health` only, legacy engine refused without lab mode |
| NFR-03 | No secrets in files, command lines, logs or responses | per-start random secrets in `.run/` with mode 600; environment variables for the JVM, curl `-K -` and `--secret-file` for tools; masked `toString`; tests generate random secrets; S05-12 greps the log for the token value |
| NFR-04 | Bounded waits | provider timeout (1..10000 ms, default 800), idempotency wait (100..30000 ms, default 3000), `waitMs` at most 5000, lab delays at most 5000, tool and script timeouts |
| NFR-05 | Correctness under concurrency | atomic idempotency claim, per-order lock, per-payment lock for refunds, synchronized `Payment` mutators, concurrent tests (20 latch-released threads) |
| NFR-06 | Determinism of the simulators and tests | fixed instrument grammar and delays, injected `Clock`, guard timeouts in provider tests 600 to 1000 ms, random-port Spring tests |
| NFR-07 | Extensibility | a new provider needs one adapter and one blueprint; the orchestration, routing and web layer do not change (S05-01, `ExtensibilityTest`) |
| NFR-08 | Testability by design | ports (`ChargePort`, `RefundPort`, `StatusPort`) and interfaces (`PaymentFacade`, `WebhookEmitter`, `RoutingStrategy`, `FeePolicy`) allow in-memory fakes; no Mockito |
| NFR-09 | Observability | lab statistics, vendor ledgers, audit trail, request id on every response and in every error log line |
| NFR-10 | Recoverability | a restart re-creates the fixture; `stop.sh` is idempotent; `reset.sh --yes` deletes only `.run/`; reconciliation recovers unknown payments within one run |
| NFR-11 | Honesty of documentation | every document carries the status `GENERATED / NOT EXECUTED`; every measurement table is blank until filled; predictions are labelled |
| NFR-12 | Portability of the lab | Java 21, Maven, curl and bash only; no Docker, no database, no extra library; macOS bash 3.2 |
| NFR-13 | Readable error contract | stable codes and statuses in the documented set; the messages are fixed texts (one message, one place: known defect 20 lists the duplicates) |
| NFR-14 | Evolvability of the lesson | ADR-001 to ADR-016 say where each pattern earns its place and where it would be over-engineering in a small gateway (known defect 13) |

## 6. Invariants

| Name | Statement | Where enforced | Where checked |
|---|---|---|---|
| INV-MONEY | Every amount is a `long` in minor units, INR only, 1..10000000; a payment's amount equals its order's total; `refundedAmount` never exceeds `amount`; fees are integers rounded down | `domain/PaymentRequest.java`, `domain/OrderCatalog.java`, `core/RequestValidation.java`, `provider/fee/*`, `domain/Payment.java#addRefund` | `PaymentRequestTest`, `RequestValidationTest`, `FeePolicyTest`, `PaymentRefundTest`, `PaymentValidationTest`, S05-02, S05-08 |
| INV-ONECHARGE | In the refactored engine one idempotency key and one order produce at most one successful vendor charge: for the idempotent vendors `charges` equals `uniqueMerchantRefs` after any number of duplicates | `idempotency/IdempotencyRegistry.java` (atomic claim), `core/PaymentService.java` (order guard under a per-order lock, charge outside the lock) | `IdempotencyRegistryTest`, `IdempotencyTest`, `OrderGuardTest`, `PaymentApiTest`, S05-03 (20 concurrent requests, vendor `charges` 1) |
| INV-STATE | A payment's status changes only through the 19 accepted (state, trigger) cells; DECLINED, FAILED and REFUNDED are terminal; every change appends one `PaymentEvent` with the next `seq` | `domain/state/*`, `domain/Payment.java#apply` (synchronized) | `PaymentStateTableTest` (all 8 states x 10 triggers), `PaymentTest`, S05-09 |
| INV-NOGUESS | An unclear provider outcome becomes UNKNOWN, never FAILED and never a failover; only NOT_PROCESSED allows the next candidate; a payment is moved from UNKNOWN or PENDING to a final state only by a provider answer, a verified webhook or a reconciliation | `core/PaymentService.java` (outcome switch), `core/Reconciler.java`, `provider/decorator/TimeoutGuardProvider.java` | `FailoverTest`, `ReconciliationTest`, `TimeoutGuardProviderTest`, S05-04, S05-05 |
| INV-ID | Payment ids are `PAY-` plus six digits from 1 in creation order, refund ids `RFD-` plus six digits, receipts `RCT-` plus the payment number; they restart at 1 after a reset | `core/PaymentStore.java`, `core/PaymentService.java`, `observer/ReceiptListener.java` | `PaymentHappyPathTest`, `RefundTest`, `ListenersTest` |
| INV-IDEM | The same key with the same fingerprint always answers with the same resource; another fingerprint is refused (422); a request that failed before creating a resource leaves no entry | `idempotency/IdempotencyRegistry.java`, `core/PaymentService.java` | `IdempotencyRegistryTest` (13), `IdempotencyTest` (8), S05-03 |
| INV-REFUND | The sum of the refunds of a payment is at most its captured amount; the payment is REFUNDED exactly when the total equals the amount, PARTIALLY_REFUNDED before; a refund is applied at the vendor once per refund reference | `domain/Payment.java#addRefund`, `core/PaymentService.java` (per-payment lock), vendors (idempotent by `refundRef`) | `PaymentRefundTest`, `RefundTest`, `RefundApiTest`, S05-08 |
| INV-WEBHOOK | A callback changes a payment only when its signature verifies and its event id is new; a late, duplicate or foreign callback never changes a terminal state (it answers 200 `duplicate` or `ignored`) | `core/WebhookProcessor.java`, `core/WebhookSigner.java`, `api/WebhookController.java` | `WebhookTest` (12), `WebhookSignerTest` (6), `WebhookApiTest` (8), S05-09 |
| INV-OBSERVE | A failing listener never changes the outcome of a payment, and exactly one receipt exists per successful payment whichever path reached SUCCEEDED | `observer/PaymentEventBus.java`, `observer/ReceiptListener.java` | `PaymentEventBusTest`, `ListenersTest`, `ObserverAndResetTest`, S05-10 |
| INV-LAYER | Dependencies point inward: `domain` imports nothing outward, `core` knows no vendor, `api` knows no vendor and no legacy engine | the package structure; the rules of FR-27 | `ArchitectureRulesTest` (7), S05-11 |
| INV-NOLEAK | No error body, log line or statistics output contains a class name, a stack trace, a file path, an instrument value, the webhook secret or the admin token | `api/ApiExceptionHandler.java`, `api/ErrorBody.java`, `config/PayPlayProperties.java#toString`, fixed messages | `InputHardeningTest`, `AdminApiTest`, `PaymentApiTest`, S05-12 |
| INV-LOOPBACK | The only listener accepts connections on `127.0.0.1` | `application.properties`, `config/StartupChecks.java` | `StartupChecksTest#aNonLoopbackServerAddressIsRefused`, `lsof` check on the Mac (pending) |

## 7. Acceptance criteria

| ID | Criterion | Source |
|---|---|---|
| AC-01 | The fixture has orders O1 99900, O2 250000, O3 4950 and no payments; `POST /lab/reset` answers `{"status":"reset","orders":3}` and ids restart at `PAY-000001` | FR-01; INV-ID |
| AC-02 | A card payment of O1 with `tok_card_ok_001` is 201 `SUCCEEDED` with provider `cardco`, fee 1998, mask `***001`; UPI `ok001@payplay` with `waitMs=3000` is 201 `SUCCEEDED` with provider `upinet`, fee 0; wallet `wal_ok_001` is 201 with provider `walletly`, fee 999 | FR-03, FR-04, FR-10, FR-11; S05-02 |
| AC-03 | 20 concurrent requests with the same key create exactly one payment (201 or 202), the rest replay with 200, `distinct_payment_ids` is 1 and the vendor `charges` is 1; 20 concurrent requests with different keys leave exactly one SUCCEEDED payment, the others 409, vendor `charges` 1; the same key with another amount is 422 `idempotency_key_reused` | FR-08, FR-09; INV-ONECHARGE; S05-03 |
| AC-04 | With cardco DOWN and `BY_METHOD` a card payment is FAILED with the vendor's code and no vendor charge; with `FAILOVER` and `zenpay` enabled it succeeds on zenpay, cardco `charges` 0, zenpay 1, with a `payment.failover` event; `tok_card_late_001` under `FAILOVER` is UNKNOWN with no failover (zenpay `charges` 0); a declined card is DECLINED and never fails over | FR-12, FR-13; INV-NOGUESS; S05-04 |
| AC-05 | With the timeout at 300 ms `tok_card_late_001` answers 202 UNKNOWN within 2500 ms while the vendor shows `charges` 1; the replay is 200 still UNKNOWN with `charges` 1; a new key for the order is 409 `payment_in_progress`; reconciliation makes it SUCCEEDED with empty `ledgerMismatches`; `tok_card_timeout_001` on O2 is UNKNOWN, then FAILED `not_found_at_provider` with `charges` 0; reconcile without a token is 401 | FR-15, FR-21, FR-23; S05-05 |
| AC-06 | The nine-case happy-path table (3 methods x ok, decline, invalid instrument) gives identical status classes on both engines; the refactored engine charges once for 20 same-key requests, the legacy engine charges at least twice; the legacy timeout is FAILED and a retry with a new key charges again; `changecost` reports `core_provider_mentions` 0 and `legacy_provider_mentions` above 0 | FR-28; S05-06 |
| AC-07 | Card is 201 immediately; UPI `slow001@payplay` without a wait is 202 PENDING and `timeline` ends SUCCEEDED with at least 1000 ms of wall clock between the call and the end (PREDICTED about 1500); with `waitMs=3000` it is 201; with `waitMs=300` it is 202 then SUCCEEDED later; `never001@payplay` stays PENDING until reconciliation; `fail001@payplay` ends DECLINED; the elapsed times are REPORT ONLY | FR-14, FR-19; S05-07 |
| AC-08 | A refund of a PENDING, UNKNOWN or DECLINED payment is 409 `invalid_refund_state`; amount 0 is 400 `invalid_refund_amount`; above the captured amount 422 `refund_exceeds_captured`; 30000 then 69900 gives REFUNDED; one more refund is 409; a replay with the same key is 200 and the vendor refund total is unchanged; an unknown payment is 404 | FR-17, FR-18; INV-REFUND; S05-08 |
| AC-09 | The events of a card payment are CREATED to PENDING to SUCCEEDED with `seq` 1 and 2; the UPI history includes the callback transition; a valid duplicate callback is `duplicate`; a late `payment.failed` for a SUCCEEDED payment is `ignored` `illegal_transition` and the status stays SUCCEEDED; a bad signature is 401 and changes nothing; a callback for another provider is `ignored` `provider_mismatch`; an unknown provider is 404 | FR-07, FR-19, FR-20; INV-STATE, INV-WEBHOOK; S05-09 |
| AC-10 | After one card payment the audit trail has `payment.created`, two `payment.state_changed` and one receipt (`receipts.issued` 1); with the faulty listener on, a payment still succeeds, `bus.listenerFailures` is above 0 and the other listeners still counted every event; a duplicate callback leaves the receipt count at one | FR-24, FR-25; INV-OBSERVE; S05-10 |
| AC-11 | `GET /lab/patterns` lists the 11 groups with every class `exists:true`; `ArchitectureRulesTest` passes with `failures=0 errors=0` | FR-27, FR-35; INV-LAYER; S05-11 |
| AC-12 | Twelve bad inputs give the exact status and `error` (bad key, bad wait, malformed JSON, unknown property, wrong type, oversize body, missing Content-Length, wrong media type, unknown order, amount mismatch, a 16-digit PAN-like instrument rejected `invalid_instrument` and not echoed, bad webhook signature); no body contains a stack trace or class name; the webhook secret and the admin token appear in no response and not in `.run/logs/app.log` | FR-29, FR-30; INV-NOLEAK; S05-12 |
| AC-13 | Default `GET /api/v1/providers` lists three names and a `zenpay` hint is 400 `unsupported_provider`; after a restart with `zenpay` four names are listed and a `zenpay` payment is 201 SUCCEEDED with the zenpay vendor ledger showing 1 charge; `core` mentions no provider name and imports no vendor | FR-32; NFR-07; S05-01 |
| AC-14 | `/lab/**` is 404 `not_found` without lab mode for every method; `--engine legacy` without `--lab` is refused by `start.sh` and by `StartupChecks` | FR-33, FR-36; NFR-02 |
| AC-15 | `POST` without `Content-Length` is 411 and a body of 4097 bytes is 413, both before any token check; a body of exactly 4096 bytes is read | FR-29; check C-15 |
| AC-16 | Every `/api/v1` and `/webhooks` response carries `X-Request-Id` and `Cache-Control: no-store`; a 65-character or illegal-character incoming id is replaced | FR-31 |
| AC-17 | `GET /lab/stats` has the sections of FR-34; `?format=flat` is `text/plain` with sorted `path=value` lines; another `format` value is 400; reading the statistics does not change them | FR-34 |
| AC-18 | Reconciliation examines only PENDING and UNKNOWN payments at least `min-age-ms` old, resolves with the three reasons of FR-21, leaves unanswerable payments unchanged, and lists `ledgerMismatches` as in FR-22 | FR-21, FR-22 |
| AC-19 | `start.sh` refuses `--engine legacy` without `--lab`, an unknown or repeated provider, `--timeout-ms` outside 1..10000, `--min-age-ms` outside 0..3600000, a bad heap and any `--port`; `reset.sh` does nothing without `--yes` | FR-38 |
| AC-20 | Every document carries the status `GENERATED / NOT EXECUTED` and every measurement table is blank until filled by the learner | NFR-11 |
| AC-21 | `bash scripts/test.sh` is predicted to run 437 declared tests (domain, state, idempotency, observer 85; core 99; port and provider 115; legacy and lab 54; api, config, architecture 84), about 479 executions (known defect 21), `skipped=2` | [10 Testing](10-TESTING.md) |
| AC-22 | The startup checks refuse the configurations of FR-36 with a message that names the property and contains no secret | FR-36; NFR-03 |
| AC-23 | The admin endpoint is 503 `admin_disabled` without a configured token, 401 with a wrong or missing token, 200 with the right one; the compare is constant time | FR-23 |
| AC-24 | The webhook secret and the admin token never appear in a command line, a log line or a response body | NFR-03; INV-NOLEAK |

## 8. Acceptance matrix: requirement to file to scenario to test to evidence

Every row names implementation files, a scenario (or "none" with a reason), the automated tests and where evidence would be recorded. Evidence status for every row: **pending: run on the Mac**. "Result file" means `.run/results/<scenario>-<timestamp>.txt`; "Surefire" means `target/surefire-reports/` and `.run/results/test-<timestamp>.txt`.
Test classes are written with their declared `@Test` counts where one class carries the evidence; classes that contain the one named test are listed by method name. The mapping was made from class and method names (read from the files); a method that is not named must be confirmed when [10 Testing](10-TESTING.md) recounts.

| Requirement | Implementation file(s) | Scenario | Test(s) | Evidence |
|---|---|---|---|---|
| FR-01 fixture | `domain/OrderCatalog.java`, `domain/Order.java`, `core/PaymentStore.java`, `config/LabResetService.java` | S05-01, S05-02, S05-08 | `DomainBasicsTest` (10), `LabApiTest` (10, the reset answer), `ObserverAndResetTest` (5) | pending: run on the Mac (Surefire, result file) |
| FR-02 money | `domain/PaymentRequest.java`, `core/RequestValidation.java` | S05-12 | `PaymentRequestTest` (8), `RequestValidationTest` (3), `PaymentValidationTest` (7), `PaymentApiTest` (14) | pending: run on the Mac |
| FR-03, FR-04 payment endpoint and statuses | `api/PaymentController.java`, `api/Limits.java`, `core/PaymentService.java`, `core/view/*` | S05-02, S05-03, S05-07 | `PaymentApiTest` (14), `PaymentHappyPathTest` (7), `InputHardeningTest` (11) | pending: run on the Mac |
| FR-05 order of checks | `core/PaymentService.java`, `core/RequestValidation.java` | S05-12, S05-03 | `PaymentValidationTest` (7), `OrderGuardTest` (6), `IdempotencyTest` (8) | pending: run on the Mac; known defect 24 |
| FR-06 instruments and masks | `core/method/*` (`MethodHandler`, `CardHandler`, `UpiHandler`, `WalletHandler`, `MethodHandlers`, `RegexMethodHandler`) | S05-02, S05-12 | `MethodHandlersTest` (6), `InputHardeningTest` (the PAN-like case) | pending: run on the Mac |
| FR-07 state machine | `domain/state/*`, `domain/Payment.java`, `domain/PaymentStatus.java`, `domain/PaymentTrigger.java` | S05-09 | `PaymentStateTableTest` (9, exhaustive over 8 x 10), `PaymentTest` (12), `DomainBasicsTest` (10) | pending: run on the Mac |
| FR-08 idempotency | `idempotency/IdempotencyRegistry.java`, `core/PaymentService.java` | S05-03 | `IdempotencyRegistryTest` (13), `IdempotencyTest` (8), `PaymentApiTest` | pending: run on the Mac; check C-08, C-19; known defect 7 |
| FR-09 order guard | `core/PaymentService.java`, `core/PaymentStore.java` | S05-03, S05-05 | `OrderGuardTest` (6) | pending: run on the Mac |
| FR-10 routing | `provider/routing/*` | S05-02, S05-04 | `RoutingStrategiesTest` (14), `ProviderRegistryTest` (5) | pending: run on the Mac |
| FR-11 fees | `provider/fee/FeePolicy.java`, `FlatFee.java`, `PercentFee.java` | S05-02 | `FeePolicyTest` (6) | pending: run on the Mac |
| FR-12, FR-13 outcomes and fail-over | `core/PaymentService.java`, `port/ProviderResult.java` | S05-04 | `FailoverTest` (7), `ProviderResultTest` (3) | pending: run on the Mac |
| FR-14 simulators | `provider/vendor/*` | S05-05, S05-07 | `CardCoClientTest` (9), `UpiNetGatewayTest` (10), `WalletlyApiTest` (6), `ZenPayClientTest` (5), `VendorSimulatorsTest` (6) | pending: run on the Mac; checks C-05, C-06; known defect 2 |
| FR-15 decorators | `provider/decorator/TimeoutGuardProvider.java`, `MeteredProvider.java`, `ProviderMetrics.java` | S05-05 | `TimeoutGuardProviderTest` (7), `MeteredProviderTest` (4), `ProviderMetricsTest` (5) | pending: run on the Mac; check C-05; known defects 8, 25 |
| FR-16 adapters | `provider/AbstractProviderAdapter.java`, `CardCoAdapter.java`, `UpiNetAdapter.java`, `WalletlyAdapter.java`, `ZenPayAdapter.java`, `*Blueprint.java`, `ProviderFactory.java` | S05-01 | `ProviderContractTest` (14, inherited by the four adapter contract classes), `CardCoAdapterContractTest`, `UpiNetAdapterContractTest` (2), `WalletlyAdapterContractTest`, `ZenPayAdapterContractTest`, `ProviderFactoryTest` (10), `ExtensibilityTest` (2) | pending: run on the Mac; known defect 21 |
| FR-17, FR-18 refunds | `core/PaymentService.java`, `domain/Payment.java#addRefund`, `domain/Refund.java` | S05-08 | `RefundTest` (12), `PaymentRefundTest` (11), `RefundApiTest` (5) | pending: run on the Mac; known defects 9, 18, 20 |
| FR-19, FR-20 webhooks and signature | `core/WebhookProcessor.java`, `core/WebhookSigner.java`, `api/WebhookController.java`, `config/InProcessWebhookEmitter.java` | S05-09, S05-07 | `WebhookTest` (12), `WebhookSignerTest` (6), `WebhookApiTest` (8), `AsyncConfirmationTest` (6), `CliGatewayTest` (11) | pending: run on the Mac; checks C-04, C-06; known defects 3, 23 |
| FR-21, FR-22 reconciliation | `core/Reconciler.java`, `core/Transitions.java` | S05-05, S05-07 | `ReconciliationTest` (11), `AdminApiTest` (6) | pending: run on the Mac; known defects 4, 16, 17 |
| FR-23 admin authentication | `api/AdminController.java`, `config/PayPlayProperties.java` | S05-05, S05-12 | `AdminApiTest` (6), `StartupChecksTest#aShortAdminTokenIsRefusedButABlankOneIsAllowed` | pending: run on the Mac; known defect 10 |
| FR-24, FR-25 observer and receipts | `observer/*` | S05-10 | `PaymentEventBusTest` (8), `PaymentDomainEventTest` (3), `ListenersTest` (11), `ObserverAndResetTest` (5) | pending: run on the Mac; known defect 11 |
| FR-26 builder | `domain/PaymentRequest.java`, `port/ProviderCharge.java` | S05-11 | `PaymentRequestTest` (8), `ProviderChargeTest` (4) | pending: run on the Mac |
| FR-27 dependency rules | the package structure | S05-11 | `ArchitectureRulesTest` (7) | pending: run on the Mac; known defect 25 |
| FR-28 legacy engine | `legacy/LegacyPaymentProcessor.java` | S05-06 | `LegacyPaymentProcessorTest` (24), `LegacyParityTest` (2), `LegacyEngineTest` (4) | pending: run on the Mac; known defects 6, 23 |
| FR-29 strict reading | `api/BodyLimitFilter.java`, `api/BodyReader.java`, `core/StrictJson.java`, `config/ServiceBeans.java` (mapper) | S05-12 | `InputHardeningTest` (11), `StrictJsonTest` (3), `PaymentApiTest` | pending: run on the Mac; checks C-02, C-15 |
| FR-30 error model | `api/ApiExceptionHandler.java`, `api/ApiErrors.java`, `api/ErrorBody.java`, `core/Errors.java` | S05-12 | `PaymentApiTest`, `InputHardeningTest`, `AdminApiTest` | pending: run on the Mac; known defects 15, 20 |
| FR-31 request id, no-store | `api/RequestIdFilter.java`, `api/NoStoreFilter.java` | S05-12 (indirect) | `InputHardeningTest#theRequestIdIsEchoedWhenValidAndReplacedWhenNot`, `InputHardeningTest#everyApiAndWebhookResponseIsNoStore` | pending: run on the Mac; check C-19 |
| FR-32 providers listing | `api/ProviderController.java`, `provider/ProviderRegistry.java` | S05-01 | `PaymentApiTest#providersListsOnlyTheEnabledProvidersAscending`, `PaymentHappyPathTest#providersViewIsAscendingAndDescribesTheRegistry`, `ProviderFactoryTest` | pending: run on the Mac |
| FR-33, FR-34 lab endpoints and statistics | `api/LabController.java`, `api/LabDisabledController.java`, `config/ServiceStats.java`, `config/LabVendors.java`, `config/LabResetService.java` | S05-10, S05-11 | `LabApiTest` (10), `LabDisabledTest` (3), `ServiceStatsTest` (4) | pending: run on the Mac; known defects 12, 19 |
| FR-35 pattern catalogue | `config/PatternCatalog.java` | S05-11 | `PatternCatalogTest` (3) | pending: run on the Mac; check C-20 |
| FR-36 startup checks | `config/StartupChecks.java`, `config/PayPlayProperties.java` | none: the application would not start (the tests cover it) | `StartupChecksTest` (9) | pending: run on the Mac; checks C-03, C-12, C-17 |
| FR-37 lab tool | `lab/*.java` | S05-03, S05-06, S05-07, S05-09 | `ArgsTest` (5), `CliDispatchTest` (6), `CliGatewayTest` (11), `ChangeCostCommandTest` (3), `JsonTest` (3) | pending: run on the Mac; checks C-07, C-16 |
| FR-38 scripts | `scripts/*.sh`, `scenarios/*.sh` | all | none: no shell test framework; `bash -n` syntax check in [02 Setup](02-SETUP.md) | pending: run on the Mac; checks C-09, C-10; known defects 14, 22 |
| FR-39 one seam, engine switch | `core/PaymentFacade.java`, `config/ServiceBeans.java` | S05-06 | `StartupChecksTest#validConfigurationsStartAndTheEngineSwitchPicksTheRightFacade`, `LegacyParityTest` (2) | pending: run on the Mac; check C-17 |
| FR-40 health | actuator, `src/main/resources/application.properties` | all (readiness) | `LabDisabledTest#theApiKeepsWorkingAndOnlyHealthIsExposed` | pending: run on the Mac |
| NFR-01 loopback | `src/main/resources/application.properties`, `config/StartupChecks.java` | all (health) | `StartupChecksTest#aNonLoopbackServerAddressIsRefused` | pending: run on the Mac (`lsof -nP -iTCP -sTCP:LISTEN`) |
| NFR-03 no secrets | `scripts/start.sh`, `scripts/lib.sh`, `config/PayPlayProperties.java` | S05-12 | `StartupChecksTest`, `AdminApiTest` (response side) | pending: run on the Mac; check C-11; known defect 14 |
| NFR-04 bounded waits | `application.properties`, `provider/decorator/TimeoutGuardProvider.java`, `idempotency/IdempotencyRegistry.java` | S05-05, S05-07 | `TimeoutGuardProviderTest`, `IdempotencyRegistryTest`, `AsyncConfirmationTest` | pending: run on the Mac; check C-13 |
| NFR-05 concurrency | `idempotency/IdempotencyRegistry.java`, `domain/Payment.java`, `core/PaymentService.java` | S05-03 | the concurrent cases of `IdempotencyRegistryTest`, `OrderGuardTest`, `IdempotencyTest`, `PaymentTest` | pending: run on the Mac; check C-08 |
| NFR-07 extensibility | `provider/ProviderBlueprint.java`, `provider/ProviderFactory.java` | S05-01 | `ExtensibilityTest` (2), `ProviderFactoryTest` | pending: run on the Mac |
| Coupled baseline versus refactor (AC-06) | `legacy/LegacyPaymentProcessor.java`, `core/PaymentService.java`, `lab/ChangeCostCommand.java` | S05-06 | `LegacyPaymentProcessorTest`, `LegacyParityTest`, `ChangeCostCommandTest` | pending: run on the Mac; check C-16 |
| Sync versus async confirmation (AC-07) | `provider/vendor/UpiNetGateway.java`, `config/InProcessWebhookEmitter.java`, `core/PaymentService.java` | S05-07 | `AsyncConfirmationTest` (6), `UpiNetGatewayTest` (10), `CliGatewayTest` (the timeline case) | pending: run on the Mac; checks C-06, C-13 |

Coverage audit (static): every FR has an implementation file. FR-38 (scripts) has no automated test because there is no shell test framework; FR-36 has no scenario because a refused start cannot run one; the timing, concurrency and framework-behaviour rows depend on behaviour that was never run (checks C-02, C-05, C-08, C-13, C-17).
The test count (437 declared `@Test` in 63 test classes plus the base class `AbstractPayPlayTest`, 479 predicted executions because `ProviderContractTest` runs once per adapter) was recounted by reading the sources and matches the generation brief; [10 Testing](10-TESTING.md) owns the per-class figures.

### 8.1 Case coverage required by the specification

| Case | Where covered |
|---|---|
| Happy path | S05-02, S05-07, S05-08, S05-09; `PaymentHappyPathTest`, `PaymentApiTest`, `RefundTest` |
| Invalid input | S05-12, S05-08 (refunds); `PaymentValidationTest`, `InputHardeningTest`, `RequestValidationTest`, `MethodHandlersTest`, `StrictJsonTest` |
| Duplicate and concurrent requests | S05-03; `IdempotencyRegistryTest`, `IdempotencyTest`, `OrderGuardTest`, the `duplicates` tool |
| Provider failure | S05-04; `FailoverTest`, `CardCoClientTest`, `WalletlyApiTest`, `VendorSimulatorsTest` |
| Provider timeout and unknown state | S05-05; `TimeoutGuardProviderTest`, `ReconciliationTest` |
| Reconciliation | S05-05, S05-07; `ReconciliationTest`, `AdminApiTest` |
| Asynchronous confirmation and callbacks | S05-07, S05-09; `AsyncConfirmationTest`, `WebhookTest`, `WebhookApiTest`, `WebhookSignerTest` |
| Refunds, partial and full | S05-08; `RefundTest`, `PaymentRefundTest`, `RefundApiTest` |
| State machine | S05-09; `PaymentStateTableTest`, `PaymentTest` |
| Strategy switch (methods, routing, fees) | S05-02; `MethodHandlersTest`, `RoutingStrategiesTest`, `FeePolicyTest` |
| Add a provider | S05-01; `ExtensibilityTest`, `ProviderFactoryTest` |
| Coupled baseline versus refactor | S05-06; `LegacyPaymentProcessorTest`, `LegacyParityTest`, `LegacyEngineTest` |
| Observer and failure isolation | S05-10; `PaymentEventBusTest`, `ListenersTest` |
| Pattern evidence and dependency rules | S05-11; `PatternCatalogTest`, `ArchitectureRulesTest` |
| Security (hardening, secrets, lab off by default) | S05-12; `InputHardeningTest`, `AdminApiTest`, `LabDisabledTest`, `StartupChecksTest` |
| Failure of the platform itself (restart, state loss) | known defect 1; `bash scripts/stop.sh` then `bash scripts/start.sh` in [08 Runbook](08-RUNBOOK.md) |

## 9. Assumptions

| ID | Assumption | If it is wrong |
|---|---|---|
| AS-01 | Spring Boot 4.0.0 resolves and its starter names are `spring-boot-starter-webmvc`, `-actuator` and `-test` (UNVERIFIED, check C-01) | Pin 4.0.3 (known defect 26) and record the exact change in [17 Verification](17-VERIFICATION.md) |
| AS-02 | Jackson 3 (`tools.jackson`) offers the strict reader options the code uses: unknown properties, trailing tokens and duplicate keys rejected (check C-02) | The 400 codes of FR-29 would differ; adapt the mapper bean and the tests |
| AS-03 | `@ConfigurationProperties` binds nested records and the placeholders `${PAYPLAY_WEBHOOK_SECRET:}` and `${PAYPLAY_ADMIN_TOKEN:}` (checks C-03, C-12) | The application would refuse to start (blank secret) even with the variables set |
| AS-04 | Cancelling a future on a virtual-thread executor interrupts the vendor's sleep, so a `timeout` call records nothing and a `late` call keeps its recorded charge (check C-05) | S05-05 would show a different vendor ledger |
| AS-05 | One scheduler thread orders the UPI confirmations and stops at shutdown (check C-06); callbacks are signed and delivered in process, not over a socket | UPI scenarios would be flaky or leak a thread |
| AS-06 | Timing bounds hold on a laptop: a 300 ms timeout gives UNKNOWN within 2500 ms, a slow UPI confirms in about 1500 ms (check C-13) | Widen the bound in the scenario, never remove the assertion silently |
| AS-07 | The learner runs one application at a time on macOS (bash 3.2) with curl, `od` and `ps` as shipped (checks C-09, C-10) | Scripts may need small portability fixes; report them as defects |
| AS-08 | The shop's backend retries a payment request with the same `Idempotency-Key` (the client contract of FR-08); a client that generates a new key per retry gets the order guard, not idempotency | A retry with a new key is stopped by FR-09, not by FR-08 |
| AS-09 | A real provider offers some lookup by merchant reference (the status query); a provider without one cannot be reconciled and needs another mechanism | The UNKNOWN state would need manual handling |
| AS-10 | Webhooks are delivered at least once and possibly out of order and late; the gateway must answer 2xx for harmless ones so the provider stops retrying | A 4xx for a late callback would make a real provider retry for days |
| AS-11 | One currency (INR), one capture per payment, no authorisation-then-capture, no chargeback, no 3-D Secure, no fraud check (known defect 5) | Out of scope; a real gateway needs all of them |
| AS-12 | Lab mode and the legacy engine are used only on the learner's own machine (known defects 6, 12) | Never run lab mode on a shared or exposed host |

## 10. Scope and exclusions

In scope: one in-memory gateway with two engines; payment creation with idempotency and an order guard; three payment methods and four simulated providers behind ports, adapters, a factory and decorators; three routing strategies and two fee strategies; a state machine; refunds; signed callbacks;
reconciliation; an event bus with listeners; strict input handling; a lab mode with statistics, vendor control and a pattern catalogue; a lab tool; twelve scenarios; 437 declared tests.

Out of scope (and why):

| Exclusion | Why | Where it is discussed |
|---|---|---|
| A database or any durable storage | The week is about object design under failure; state is in memory ([ADR-001](adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), known defect 1) | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) |
| Multi-instance idempotency, a distributed lock, an outbox, a durable event log | Needs shared storage; the registry is one object in one process (known defects 1, 7) | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md), [14 Cloud mapping](14-CLOUD-MAPPING.md) |
| Real provider APIs, TLS to a provider, provider authentication, socket-level timeouts | The providers are in-process simulators with invented APIs (known defect 2) | [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) |
| Retries with backoff, a circuit breaker, a bulkhead | Deliberately not built: a blind retry of a charge is dangerous ([ADR-013](adr/ADR-013-failover-only-on-not-processed.md)); the retry and breaker patterns belong to a later week (known defect 8) | [04 Concepts](04-CONCEPTS.md), [05 Notes](05-NOTES.md) |
| Scheduled or automatic reconciliation, alerting | Reconciliation runs only when called (known defect 4) | [08 Runbook](08-RUNBOOK.md), [20 Incidents and RCA](20-INCIDENTS-AND-RCA.md) |
| Authorisation then capture, chargebacks, multi-currency, fraud checks, 3-D Secure, tokenisation vault, PCI scope | Out of the learning goal (known defect 5); the instruments are fictional strings | [12 Security](12-SECURITY.md) |
| Webhook replay window, per-provider secrets, secret rotation | One shared HMAC secret and a remembered event id only (known defect 3) | [12 Security](12-SECURITY.md) |
| Operator identity, admin token rotation, rate limiting | One shared lab token (known defect 10) | [12 Security](12-SECURITY.md) |
| Authentication of shoppers and merchants | The lab is loopback only; the shop's own authentication is out of scope | [12 Security](12-SECURITY.md) |
| Asynchronous event bus, an outbox, a message broker | The bus is synchronous on purpose (known defect 11) | [ADR-008](adr/ADR-008-observer-event-bus-with-failure-isolation.md) |
| Fixing the legacy engine | Its defects are the lesson (known defect 6) | [ADR-015](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md) |
| The full million-user model | Week 05 is not a listed week; item 2 (a slow dependency in the request path) appears in miniature through the provider timeout and `waitMs` (S05-05, S05-07); bounded admission is Weeks 02 and 04 | [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md), [19 Capacity planning](19-CAPACITY-PLANNING.md) |

## 11. Requirement-to-specification trace

Authority: [Senior_Architect_Claude_Master_Prompt_v3.md](../../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md).

### 11.1 Section 4 and 4A, Week 05 (PayPlay)

| Spec statement | Where satisfied |
|---|---|
| Week 05 topics: SOLID, GRASP, Strategy, Factory, Adapter, Decorator, Observer, Builder, State, Template Method, dependency inversion | FR-10, FR-11, FR-15, FR-16, FR-24, FR-26, FR-27, FR-07, FR-39; [04 Concepts](04-CONCEPTS.md); [ADR-003](adr/ADR-003-strategy-for-methods-routing-and-fees.md) to [ADR-010](adr/ADR-010-dependency-inversion-ports-and-architecture-test.md) |
| Scenarios: add a payment provider, provider failure, duplicate request, switch strategy, compare coupled baseline and refactor | S05-01, S05-04, S05-03, S05-02, S05-06 |
| Business workflow: a shopper pays order O1 (INR 999) with a simulated card, UPI or wallet; the merchant requests a refund; fake tokens only; provider adapters and a payment state machine | UC-01..UC-06; FR-01..FR-18; AC-02, AC-08 |
| Add a provider without changing the core orchestration | FR-16; NFR-07; AC-13; S05-01 |
| A duplicate payment produces one charge | FR-08, FR-09; INV-ONECHARGE; AC-03; S05-03 |
| A provider timeout has an explicit unknown state and reconciliation | FR-12, FR-15, FR-21; INV-NOGUESS; AC-05; S05-05 |
| An invalid refund is rejected | FR-17, FR-18; INV-REFUND; AC-08; S05-08 |
| Demonstrate each specified pattern with actual code and tests | FR-35; AC-11; S05-11; the ADRs; [06 Code walkthrough](06-CODE-WALKTHROUGH.md) |

### 11.2 Sections 5, 7 and 7A.A to 7A.E

| Spec statement | Where satisfied |
|---|---|
| The 22 documents and the ADR set per week (section 5) | This folder: README, `docs/01` .. `docs/22`, `docs/adr/` with ADR-001 .. ADR-016 |
| Scripts `start`, `stop`, `health`, `seed`, `test`, `run-scenario`, guarded `reset`; bounded waits; no sudo; macOS-compatible | FR-38; `scripts/`; NFR-04, NFR-12 |
| Intentionally flawed baseline, isolated and marked | FR-28; `payplay.engine=legacy`; lab mode only |
| Acceptance matrix with happy path, invalid input, concurrency, dependency failure, recovery, duplicate, visibility | Sections 8 and 8.1 |
| Deterministic tests, separation of performance experiments from correctness assertions | NFR-05, NFR-06; the REPORT ONLY measurements of S05-05 and S05-07 |
| 7A.C: conditional branching baseline versus Strategy, Factory and Adapter; duplicate payment and provider timeout; synchronous versus asynchronous simulated payment confirmation | FR-28, FR-08, FR-15, FR-19; S05-06, S05-03, S05-05, S05-07; ADR-014, ADR-015 |
| Scenario ID, business impact, prerequisites, commands, expected symptoms (predicted), hypotheses, fix, rollback, cleanup, production adaptation (7A.A) | Every `scenarios/S05-nn.sh` header; [09 Scenarios](09-SCENARIOS.md) |
| Blank measured-result tables, illustrative calculations labelled | [11 Performance](11-PERFORMANCE.md); [07 Configuration](07-CONFIGURATION.md) section 17; NFR-11 |
| Technology comparisons, capacity planning, incidents, migration, decision defence (7A.B) | [18](18-TECHNOLOGY-COMPARISONS.md), [19](19-CAPACITY-PLANNING.md), [20](20-INCIDENTS-AND-RCA.md), [21](21-MIGRATION-AND-EVOLUTION.md), [22](22-DECISION-DEFENSE.md) |
| 7A.D item 2 (a slow dependency inside the request path) in miniature | S05-05, S05-07; Weeks 02 and 04 host admission and deadlines |
| 7A.E completion gates and coverage audit | [SCENARIO_COVERAGE](../SCENARIO_COVERAGE.md); [17 Verification](17-VERIFICATION.md) |

## 12. Traceability pointers

- Scenario detail: [09 Scenarios](09-SCENARIOS.md). Test detail: [10 Testing](10-TESTING.md). Week map: [SCENARIO_COVERAGE](../SCENARIO_COVERAGE.md).
- Check definitions and the known-defects list: [17 Verification](17-VERIFICATION.md) (sections 4 and 8).
- Decisions: [ADR index](adr/README.md); ADR-001 (FR-01, INV-ID, NFR-10), ADR-002 (FR-02, INV-MONEY), ADR-003 (FR-06, FR-10, FR-11), ADR-004 (FR-16, FR-32, NFR-07), ADR-005 (FR-16), ADR-006 (FR-15, NFR-04), ADR-007 (FR-07, INV-STATE),
  ADR-008 (FR-24, FR-25, INV-OBSERVE), ADR-009 (FR-26), ADR-010 (FR-27, INV-LAYER), ADR-011 (FR-08, FR-09, INV-IDEM, INV-ONECHARGE), ADR-012 (FR-12, FR-21, FR-22, INV-NOGUESS), ADR-013 (FR-13, INV-NOGUESS), ADR-014 (FR-19, FR-20, INV-WEBHOOK),
  ADR-015 (FR-28), ADR-016 (NFR-01, NFR-02, NFR-03, FR-33, FR-36).
- Concepts behind each requirement: [04 Concepts](04-CONCEPTS.md); architecture: [03 Architecture](03-ARCHITECTURE.md); configuration: [07 Configuration](07-CONFIGURATION.md); operations: [08 Runbook](08-RUNBOOK.md); setup: [02 Setup](02-SETUP.md).
