# 05 - Study Notes (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started, tested or measured. Every number is labelled PREDICTED (derived from
stated assumptions or from reading the code), ILLUSTRATIVE (a worked example), ASSUMPTION (an input you must defend and replace by a measured value),
ESTIMATE or UNVERIFIED. There are no measurements anywhere in this document. Wherever a sentence depends on Spring Boot 4 / Spring 7 / Tomcat 11 /
Jackson 3 or the macOS JDK 21 behaviour it is marked "verify on the Mac" and points at a check id (C-01 .. C-20, defined in
[17-VERIFICATION.md](17-VERIFICATION.md)). Tests named here are PREDICTED to pass; none was executed.

These notes are for revision. They do not repeat the diagrams of [03-ARCHITECTURE.md](03-ARCHITECTURE.md), the long-form theory of
[04-CONCEPTS.md](04-CONCEPTS.md) or the file-by-file tour of [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md). They give you compact mental models with
kid-friendly analogies, cheat sheets and decision tables, formulas you can recompute by hand, worked examples at three difficulty tiers (beginner,
intermediate, advanced; at least three of each), a production checklist, anti-patterns, a failure-mode cheat sheet, a list of common mistakes, one-page
summaries, a revision summary and a glossary. Reusable capacity formulas live in [CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md); the pattern
catalogue in [ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md).

Contents: 1 Mental models, 2 Cheat sheets, 3 Decision tables, 4 Formulas, 5 Worked examples (5.1 beginner, 5.2 intermediate, 5.3 advanced),
6 Production checklist, 7 Anti-patterns, 8 Failure-mode cheat sheet, 9 Common mistakes, 10 One-page summaries, 11 What this week does not teach,
12 Revision summary, 13 Glossary.

Fixed facts used everywhere (read from the code and the brief): port 20501 on 127.0.0.1, one process, no database, no Docker, state in memory (a restart
forgets payments, keys and event ids and re-creates the fixture); orders O1=99900, O2=250000, O3=4950 minor units of INR; money is `long` minor units,
valid amounts 1..10000000; payment ids `PAY-000001`, refund ids `RFD-000001`, receipt numbers `RCT-000001`; engine `payplay.engine=refactored` (default) or
`legacy` (lab only); lab endpoints only with `payplay.lab.enabled=true` (else 404 `not_found`). Everything is fictional.

---

## 1. Mental models

### 1.1 Coupling is a box that knows every toy's lid

The legacy `pay` method opens each vendor's lid itself. The refactored `PaymentService` only says "charge" to anything shaped like `PaymentProvider`. You
pay for the second design with more small classes; you get a core that names no vendor (`core_provider_mentions` PREDICTED 0).

### 1.2 Strategy is a menu; Factory is the kitchen door; Adapter is the plug converter

Strategy: three ways to pick a provider, one menu. Factory: you order "cardco" and the kitchen (`ProviderFactory`) builds it with its two wrappers.
Adapter: CardCo speaks "code 00", Walletly speaks "ok=true", UpiNet speaks "ACCEPTED"; the adapter translates all of them into the five words of
`ProviderResult`.

### 1.3 Template Method is a recipe card; Decorator is wrapping paper

`AbstractProviderAdapter.charge` is the printed recipe (steps and error policy fixed); each adapter fills in the vendor lines. `TimeoutGuardProvider` and
`MeteredProvider` are layers of wrapping around the same gift; the metered layer is outermost and so counts the guard's verdict.

### 1.4 State is a traffic light; UNKNOWN is the flashing amber

From green you may go to amber; from red you may not jump to "go". A payment in SUCCEEDED can only be refunded. UNKNOWN is the honest "the light is not
visible": block the road (the order guard), do not guess, and ask the other party (reconciliation).

### 1.5 Observer is the school bell; an exception in one listener is a child who trips, not a bell that stops

`PaymentEventBus.publish` catches each listener's exception and counts it, then carries on. A child who is slow (a slow listener) still holds up the
whole class because the bell is synchronous.

### 1.6 Idempotency key is a cloakroom ticket; fingerprint is the coat's description; the order guard is "this seat is taken"

Same ticket, same coat: you get the same coat back (`200` replay). Same ticket, another coat: refused (422). A different ticket for the same seat:
refused by the seat rule (409). Three layers for three mistakes.

### 1.7 A timeout is a locked door with a sound behind it

You do not know whether the shop is empty or busy inside. Wait outside (UNKNOWN), do not go and buy elsewhere (no failover), phone and ask
(`queryStatus`).

### 1.8 A webhook is a doorbell that may ring twice and may be a prankster

Check the secret handshake (HMAC), keep a list of rings you already answered (event id), and open the door only if the visitor is expected (the state
machine accepts the trigger). Say "thank you" (2xx) to every authentic ring so that the visitor stops pressing.

### 1.9 `waitMs` is standing at the counter with a buzzer

You may stand at the counter for at most 5 seconds. While you stand, the counter has one fewer clerk.

---

## 2. Cheat sheets

### 2.1 Endpoints and headers

| Endpoint | Rules (short) |
|---|---|
| `POST /api/v1/payments` | header `Idempotency-Key` (required); query `waitMs` 0..5000; body `orderId`, `amount`, `currency`, `method`, `instrument`, optional `provider` |
| `GET /api/v1/payments/{id}` | 200 view; bad id 400 `invalid_payment_id`; unknown 404 `payment_not_found` |
| `GET /api/v1/payments?orderId=O1` | 200 `{"items":[...]}`; missing or bad 400 `invalid_order_id`; unknown order 404 `unknown_order` |
| `GET /api/v1/payments/{id}/events` | 200 `{"paymentId":..., "items":[...]}`, `seq` from 1 |
| `POST /api/v1/payments/{id}/refunds` | header `Idempotency-Key`; body `amount`, `reason` (1..100 chars) |
| `GET /api/v1/providers` | enabled providers ascending: name, methods, asynchronous, fee text |
| `POST /webhooks/{provider}` | header `X-Provider-Signature` (lower-case hex HMAC-SHA256 of the raw body); body `eventId`, `merchantRef`, `event` |
| `POST /api/v1/admin/reconcile` | header `X-Admin-Token`; 503 `admin_disabled` without a configured token; 401 `unauthorized` |
| `GET /actuator/health` | the only actuator endpoint |
| `/lab/**` | only with `payplay.lab.enabled=true`, loopback, no token (defect 12) |

Every response has `X-Request-Id` and `Cache-Control: no-store` on `/api/v1`. POST bodies: `Content-Length` required (411 `length_required`), at most 4096
bytes (413 `payload_too_large`), media type exactly `application/json` with an optional UTF-8 charset (415 `unsupported_media_type`); the size and media
filters answer BEFORE any token or JSON check.

### 2.2 Success statuses of a payment POST

| Status | Meaning | Examples |
|---|---|---|
| 201 | created and final | SUCCEEDED, DECLINED, FAILED (a decline is still a created resource) |
| 202 | created, not final | PENDING (UPI without a final answer yet), UNKNOWN (timeout) |
| 200 + `Idempotent-Replay: true` | replay of the same key and fingerprint | shows the CURRENT state |

### 2.3 Error codes by status

| Status | Codes |
|---|---|
| 400 | `invalid_idempotency_key`, `invalid_request`, `malformed_json`, `invalid_wait`, `invalid_payment_id`, `invalid_order_id`, `invalid_currency`, `unsupported_method`, `invalid_instrument`, `unsupported_provider`, `invalid_refund_amount`, `invalid_webhook` |
| 401 | `unauthorized` (admin), `webhook_signature_invalid` |
| 404 | `unknown_order`, `payment_not_found`, `unknown_provider`, `not_found` |
| 405, 406 | `method_not_allowed`; `not_acceptable` and `request_error` may appear from the MVC handler (defect 15) |
| 409 | `order_already_paid`, `payment_in_progress`, `invalid_refund_state`, `illegal_transition`, `idempotency_abandoned` |
| 411, 413, 415 | `length_required`, `payload_too_large`, `unsupported_media_type` |
| 422 | `amount_mismatch`, `provider_not_capable`, `no_provider_for_method`, `idempotency_key_reused`, `refund_exceeds_captured`, `refund_declined` |
| 500, 502, 503 | `internal_error`; `provider_unavailable`; `request_in_progress`, `admin_disabled` |

The body is always `{"status":409,"error":"order_already_paid","message":"..."}`. Compare `error`, never `message`. Messages never contain a stack trace,
a class name or the instrument.

### 2.4 The five provider outcomes and what each triggers

| Outcome | Trigger / next | Failover? | Reconcile? |
|---|---|---|---|
| APPROVED | `PROVIDER_SUCCESS`, SUCCEEDED | no | not needed |
| DECLINED | `PROVIDER_DECLINE`, DECLINED, `failureCode` = vendor code | no | not needed |
| ACCEPTED_PENDING | stay PENDING, wait for the webhook (or `waitMs`) | no | yes, if the callback is lost |
| NOT_PROCESSED | next candidate, else `PROVIDER_FAILURE` (FAILED) | YES, the only outcome that fails over | no (nothing exists) |
| UNKNOWN | `PROVIDER_TIMEOUT`, UNKNOWN | NEVER | yes |

### 2.5 State table (19 accepted cells of 80, proved by `PaymentStateTableTest`)

| From | Accepts |
|---|---|
| CREATED | SENT to PENDING; PROVIDER_FAILURE to FAILED |
| PENDING | PROVIDER_SUCCESS / RECONCILED_SUCCESS to SUCCEEDED; PROVIDER_DECLINE / RECONCILED_DECLINE to DECLINED; PROVIDER_FAILURE / RECONCILED_FAILURE to FAILED; PROVIDER_TIMEOUT to UNKNOWN |
| UNKNOWN | the same as PENDING without PROVIDER_TIMEOUT |
| SUCCEEDED, PARTIALLY_REFUNDED | REFUND_PARTIAL to PARTIALLY_REFUNDED; REFUND_FULL to REFUNDED |
| DECLINED, FAILED, REFUNDED | nothing |

Counts: 2 + 7 + 6 + 2 + 2 = 19. `terminal()`: DECLINED, FAILED, REFUNDED. `settled()`: everything except CREATED, PENDING, UNKNOWN.

### 2.6 Providers

| Provider | Methods | Mode | Fee | Fee text | Idempotent by merchantRef? |
|---|---|---|---|---|---|
| `cardco` | CARD | synchronous | `PercentFee(200)` | "2.00 percent of the amount" | yes |
| `upinet` | UPI | asynchronous (webhook) | `FlatFee(0)` | "flat 0 minor units" | yes |
| `walletly` | WALLET | synchronous | `PercentFee(100)` | "1.00 percent of the amount" | NO: a second `debit` charges again |
| `zenpay` | CARD | synchronous | `FlatFee(1000)` | "flat 1000 minor units" | yes; registered only when listed in `payplay.providers.enabled` |

Default enabled list: `cardco,upinet,walletly`.

### 2.7 Simulated instruments and timings (guard timeout default 800 ms)

| Instrument grammar | Keyword | Vendor behaviour | Gateway result with the default guard (PREDICTED) |
|---|---|---|---|
| CardCo `^tok_card_(ok\|decline\|slow\|timeout\|late\|error)_[0-9]{3}$` | `ok` | approve at once | 201 SUCCEEDED |
| | `decline` | code 51, `insufficient_funds` | 201 DECLINED |
| | `slow` | approve after 300 ms | 201 SUCCEEDED (300 < 800) |
| | `timeout` | sleeps 5000 ms, records nothing | 202 UNKNOWN after about 800 ms, vendor charges 0 |
| | `late` | RECORDS the charge, answers after 1500 ms | 202 UNKNOWN after about 800 ms, vendor charges 1 |
| | `error` | throws before recording | NOT_PROCESSED `provider_down`: 201 FAILED (one candidate) |
| Walletly `^wal_(ok\|low\|timeout\|late\|error)_[0-9]{3}$` | `ok`, `low` (decline `insufficient_balance`), `timeout`, `late`, `error` | as CardCo | as CardCo; Walletly itself is not idempotent |
| UpiNet `^(ok\|slow\|fail\|never)[0-9]{3}@payplay$` | `ok` | collect accepted; confirms `payment.succeeded` after 200 ms | 202 PENDING, then SUCCEEDED |
| | `slow` | confirms success after 1500 ms | 202 PENDING, then SUCCEEDED about 1500 ms later |
| | `fail` | confirms `payment.declined` after 200 ms | 202 PENDING, then DECLINED |
| | `never` | records the success, NEVER emits | 202 PENDING until reconcile (query answers APPROVED) |
| ZenPay | same card grammar and behaviour as CardCo | | as CardCo |

Vendor modes (lab only): `DOWN` makes every call throw the vendor's own connection exception (charge: NOT_PROCESSED `provider_down`; status query:
UNKNOWN `provider_down`); `SLOW` adds `delayMs` (0..5000) before every call; an interrupt during the delay aborts the call before anything is recorded.

### 2.8 Routing modes

| Mode | Candidates | Notes |
|---|---|---|
| `BY_METHOD` (default) | the first capable provider ascending by name | CARD gives `cardco` even when `zenpay` is enabled |
| `FAILOVER` | every capable provider ascending by name | next candidate only after NOT_PROCESSED |
| `LOWEST_FEE` | the capable provider with the lowest fee for the amount | ties go to the first name; break-even for CARD at 50000 |
| any mode with a hint | the hinted provider alone | unknown hint 400 `unsupported_provider`; not capable 422 `provider_not_capable` |

### 2.9 Defaults and limits in one place

| Setting | Default | Range | Effect |
|---|---|---|---|
| `payplay.provider.timeout-ms` | 800 | 1..10000 | the guard timeout |
| `payplay.idempotency.wait-ms` | 3000 | 100..30000 | how long a duplicate waits for the original (503 `request_in_progress`) |
| `payplay.reconcile.min-age-ms` | 0 | 0..3600000 | minimum age before reconciliation examines a payment |
| `waitMs` (query) | 0 | 0..5000 | bounded synchronous wait for an asynchronous confirmation |
| body limit | 4096 bytes | fixed | 413 above |
| webhook secret | per start | at least 16 characters | `StartupChecks` refuse otherwise |
| admin token | per start | blank (503) or at least 16 characters | `X-Admin-Token` |

---

## 3. Decision tables

### 3.1 What does the gateway answer to a repeat?

| Same key already claimed? | Same fingerprint? | State of the original request | Answer |
|---|---|---|---|
| no | n/a | n/a | fresh: validate, claim, guard, create, charge |
| yes | yes | finished | `200`, `Idempotent-Replay: true`, CURRENT payment state |
| yes | yes | still running | the duplicate waits up to `idempotency.wait-ms`, then `200` (or 503 `request_in_progress` on timeout) |
| yes | yes | the original failed before a payment existed | 409 `idempotency_abandoned` for waiters; a later retry is a fresh claim |
| yes | no | any | 422 `idempotency_key_reused`, nothing charged |

The fingerprint covers `orderId|amount|currency|method|instrument|providerHint`, not `waitMs`. For refunds the scope is `refund` and the fingerprint is
`paymentId|amount|reason`. Scopes are separate: the same key string may be used once for a payment and once for a refund.

### 3.2 What should I do with a provider answer? (orchestration view)

| Answer | Payment next | Candidate loop | Client sees |
|---|---|---|---|
| APPROVED | SUCCEEDED | stop | 201 |
| DECLINED | DECLINED | stop | 201 with `failureCode` |
| ACCEPTED_PENDING | stays PENDING | stop | 202 (or 201 if `waitMs` caught the confirmation) |
| NOT_PROCESSED, next exists | stays PENDING, event `payment.failover` | continue | not yet |
| NOT_PROCESSED, last candidate | FAILED | stop | 201 FAILED, `failureCode` e.g. `provider_down` |
| UNKNOWN | UNKNOWN | stop, never fail over | 202 |
| exception escaped (a bug) | FAILED `internal_error` | stop | 500 `internal_error`; the key is freed |

### 3.3 Reconciliation: what does the vendor's answer do to a PENDING or UNKNOWN payment?

| Vendor `queryStatus` | Trigger | New status | Note |
|---|---|---|---|
| APPROVED | `RECONCILED_SUCCESS` | SUCCEEDED | receipt issued by the listener |
| DECLINED | `RECONCILED_DECLINE` | DECLINED | `failureCode` = vendor code |
| NOT_PROCESSED (no record) | `RECONCILED_FAILURE` | FAILED, `failureCode` `not_found_at_provider` | only safe if the vendor cannot still record it later |
| ACCEPTED_PENDING (UPI still scheduled) | none | unchanged | counted in `stillUnknown` |
| UNKNOWN (vendor down or slow) | none | unchanged | counted in `stillUnknown`; ledger check may show a false line (defect 16) |

### 3.4 What should a client do?

| Status and code | Client action |
|---|---|
| 201 / 202 | store `paymentId`; on 202 poll `GET /api/v1/payments/{id}` or ask the merchant to reconcile; never charge again |
| 200 + `Idempotent-Replay: true` | the first answer was lost; use this one |
| 400, 411, 413, 415, 422 (not `idempotency_key_reused`) | fix the request; do not retry unchanged |
| 422 `idempotency_key_reused` | client bug: use a new key for a new intention |
| 409 `payment_in_progress` | poll the earlier payment; do not start another |
| 409 `order_already_paid` | stop: the order is paid |
| 409 `idempotency_abandoned` | the original failed before a result existed: retry with the same key |
| 500 `internal_error` | the key is freed; check the order's payments before retrying |
| 502 `provider_unavailable` (refund) | nothing was recorded; retry the same key (the vendor dedupes by `refundRef`) |
| 503 `request_in_progress` | the original is slow; retry the same key later |

### 3.5 Should I add this pattern? (three questions, in order)

1. Is there already a second variant, or a dated plan for one? If no: do not add the abstraction yet.
2. Can the change be made by editing ONE place today? If yes, the pattern buys nothing yet.
3. Does a test or a scenario prove it works and prove the old code path is closed? If not, the pattern is decoration.

---

## 4. Formulas

### 4.1 Fees and the break-even

`fee = floor(amount x basisPoints / 10000)` for `PercentFee`; `fee = minor` for `FlatFee`. Break-even of cardco (200 bp) against zenpay (1000 flat) is
`amount x 200 / 10000 = 1000`, so `amount = 50000`. Below, cardco is cheaper; above, zenpay; equal goes to the first name (cardco).

### 4.2 Held request threads for a bounded wait (Little's law)

`L = lambda x W` with `lambda` requests per second and `W` seconds held. ASSUMPTION lambda = 20/s, slow UPI W = 1.5 s with `waitMs>=1500`: `L = 30`.
With `waitMs=0`, W is a few milliseconds, `L` about 0.1. The worst case per request is `waitMs` itself (at most 5 s): lambda = 20/s gives `L = 100`.

### 4.3 Who waits for whom in the idempotency claim

The fresh caller calls `complete` BEFORE it waits for an asynchronous confirmation (`awaitConfirmation` comes after `complete`), so a duplicate of a UPI
request never waits for the UPI confirmation. A duplicate of a synchronous card payment waits for the original's charge, at most one guard timeout per
candidate that did NOT return NOT_PROCESSED (so about 800 ms by default); the default `wait-ms` of 3000 leaves room.

### 4.4 The cost of one double charge

`n charges x amount`. Legacy, 20 identical requests for O1 PREDICTED to charge 20 times: `20 x 99900 = 1,998,000` minor units, INR 19,980.00, instead of
INR 999.00 (the scenario only asserts at least 2 charges). The refactored engine charges once because the claim lets exactly one request through.

### 4.5 Guard against vendor delay: UNKNOWN or answer?

Rule: the gateway answers the vendor's result when `vendor delay < guard timeout`, otherwise UNKNOWN `provider_timeout`. Boundary values race (check C-13);
test with margins. Whether the charge exists depends on the keyword, not on the guard: `late` records first (charge exists), `timeout` and a `SLOW` vendor
delay record nothing before the sleep ends (an interrupt aborts the call before it records).

### 4.6 Length of a payment's event history

Card success: 2 events (`SENT`, `PROVIDER_SUCCESS`). UPI confirmed by webhook: 2 (`SENT`, `PROVIDER_SUCCESS`). Late card resolved by reconcile: 3 (`SENT`,
`PROVIDER_TIMEOUT`, `RECONCILED_SUCCESS`). Each accepted refund adds 1. A failover adds 0 state events (it is a bus event `payment.failover`, not a
payment event).

### 4.7 Reconciliation minimum age

A payment is examined only when `now - createdAt >= min-age-ms`. With `--min-age-ms 5000` a payment created 1 s ago is NOT examined: `examined` 0,
`resolved` 0, which is the usual cause of "reconcile did nothing".

---

## 5. Worked examples (ILLUSTRATIVE)

### 5.1 Beginner

#### N-B1. The nine-case happy-path table (S05-06) on the refactored engine

| Method | Instrument | Status | Payment status |
|---|---|---|---|
| CARD | `tok_card_ok_001` | 201 | SUCCEEDED |
| CARD | `tok_card_decline_001` | 201 | DECLINED (`insufficient_funds`) |
| CARD | `bad-token` | 400 `invalid_instrument` | no payment |
| UPI | `ok001@payplay` | 202 (no `waitMs`) | PENDING, then SUCCEEDED |
| UPI | `fail001@payplay` | 202 | PENDING, then DECLINED |
| UPI | `bad@x` | 400 `invalid_instrument` | no payment |
| WALLET | `wal_ok_001` | 201 | SUCCEEDED |
| WALLET | `wal_low_001` | 201 | DECLINED (`insufficient_balance`) |
| WALLET | `bad_wallet` | 400 `invalid_instrument` | no payment |

The scenario compares status CLASSES (`2xx 2xx 4xx` three times) on both engines because the refactored UPI answers 202 and the legacy UPI blocks and
answers 201; both are 2xx.

#### N-B2. Fees for each order and provider

| Order | Amount | cardco (200 bp) | zenpay (flat) | walletly (100 bp) | upinet (flat 0) |
|---|---|---|---|---|---|
| O1 | 99900 | 1998 | 1000 | 999 | 0 |
| O2 | 250000 | 5000 | 1000 | 2500 | 0 |
| O3 | 4950 | 99 | 1000 | 49 | 0 |

Check O3 walletly: `4950 x 100 / 10000 = 49.5`, rounded down to 49. Providers only serve their own methods: the table shows what the fee WOULD be.

#### N-B3. Read one payment (ILLUSTRATIVE shape, timestamps invented)

`{"paymentId":"PAY-000001","orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrumentMask":"***001","provider":"cardco","fee":1998,`
`"status":"SUCCEEDED","refundedAmount":0,"failureCode":null,"createdAt":"2026-01-01T10:00:00Z","updatedAt":"2026-01-01T10:00:00Z"}`.
The instrument is masked, the fee is the first routing candidate's fee, `failureCode` is null for a success (how Jackson 3 prints a null is part of check
C-02; verify on the Mac). Header `Location: /api/v1/payments/PAY-000001` accompanies a 201 or 202.

#### N-B4. Which pattern is this? (point at the class)

`CardHandler` is Strategy; `ProviderFactory` is Factory; `CardCoAdapter` is Adapter and a Template Method subclass; `TimeoutGuardProvider` is Decorator;
`PaymentEventBus` is Observer's subject; `PaymentState` is State; `ProviderCharge.builder()` is Builder; `ArchitectureRulesTest` is Dependency Inversion made
executable; `IdempotencyRegistry` is a GRASP Pure Fabrication.

### 5.2 Intermediate

#### N-I1. Guard timeout against vendor behaviour (card, one candidate; PREDICTED)

| Keyword | Guard 200 ms | Guard 800 ms (default) | Guard 2000 ms |
|---|---|---|---|
| `ok` | SUCCEEDED | SUCCEEDED | SUCCEEDED |
| `slow` (300 ms) | UNKNOWN, charges 0 (aborted before recording) | SUCCEEDED | SUCCEEDED |
| `late` (records, answers at 1500 ms) | UNKNOWN, charges 1 | UNKNOWN, charges 1 | SUCCEEDED after about 1500 ms |
| `timeout` (5000 ms, never records) | UNKNOWN, charges 0 | UNKNOWN, charges 0 | UNKNOWN, charges 0 |
| `error` | FAILED `provider_down`, charges 0 | same | same |

`slow` at guard 200 ms leaves charges 0 because the approval sleeps BEFORE recording; `late` leaves a charge because it records BEFORE sleeping. That
asymmetry is the whole point of having both keywords.

#### N-I2. UPI timelines with `waitMs` (PREDICTED, wall clock from the pay call)

| Instrument | `waitMs` | Response | Final status and when |
|---|---|---|---|
| `ok001@payplay` | 0 | 202 PENDING in a few ms | SUCCEEDED at about 200 ms |
| `ok001@payplay` | 3000 | 201 SUCCEEDED at about 200 ms | already final |
| `slow001@payplay` | 0 | 202 PENDING | SUCCEEDED at about 1500 ms |
| `slow001@payplay` | 300 | 202 PENDING at about 300 ms | SUCCEEDED at about 1500 ms |
| `slow001@payplay` | 3000 | 201 SUCCEEDED at about 1500 ms | already final |
| `fail001@payplay` | 3000 | 201 DECLINED at about 200 ms | final |
| `never001@payplay` | 3000 | 202 PENDING after 3000 ms | PENDING until `reconcile` answers SUCCEEDED |

S05-07 asserts at least 1000 ms of wall clock between the pay call and the end of `timeline` for `slow001@payplay` without a wait, measured by the scenario
itself; the elapsed times of the three modes are REPORT ONLY.

#### N-I3. A five-request conversation (O1, CARD, default engine)

| # | Key | Body | Answer | Why |
|---|---|---|---|---|
| 1 | A | `tok_card_ok_001` | 201 SUCCEEDED | fresh |
| 2 | A | `tok_card_ok_001` | 200 replay | same key, same fingerprint |
| 3 | A | `tok_card_decline_001` | 422 `idempotency_key_reused` | same key, different instrument |
| 4 | B | `tok_card_ok_001` | 409 `order_already_paid` | order guard; the claim for B is abandoned |
| 5 | B | `tok_card_ok_001` | 409 `order_already_paid` | errors are never stored, so B was free to try again and met the same guard |

Vendor ledger after the five: 1 charge. The scenario S05-03 uses the same shapes with 20 concurrent requests.

### 5.3 Advanced

#### N-A1. Why a refund lock held across a vendor call is a trade-off (defect 18; PREDICTED arithmetic)

Refunds of ONE payment are serialised by a lock that is held while the provider refunds. ASSUMPTION vendor `SLOW` with `delayMs=500` (below the 800 ms guard):
three concurrent refunds of the same payment finish at about 500, 1000 and 1500 ms; the third waits about 1000 ms for the lock. With `delayMs=900` (above the
guard) each refund times out at about 800 ms, answers 502 `provider_unavailable` and records nothing (the delay precedes any vendor recording), so three
queued refunds take about 800, 1600 and 2400 ms. Refunds of DIFFERENT payments do not queue. The charge path holds no lock across a provider call at all.

#### N-A2. Failure injection matrix (lab: `POST /lab/vendors/{name}/mode?mode=...`; PREDICTED)

| Vendor state | Routing | Card instrument | Result |
|---|---|---|---|
| cardco DOWN | `BY_METHOD` | `tok_card_ok_001` | FAILED `provider_down`, cardco charges 0 |
| cardco DOWN | `FAILOVER` + zenpay enabled | `tok_card_ok_001` | SUCCEEDED on zenpay, event `payment.failover` |
| cardco DOWN | `FAILOVER` | hint `cardco` | FAILED: a hint routes to that provider alone, even when it is down |
| cardco UP | `FAILOVER` | `tok_card_late_001` | UNKNOWN, no failover, zenpay charges 0 |
| cardco UP | `FAILOVER` | `tok_card_decline_001` | DECLINED, no failover |
| cardco SLOW 2000 ms | any | `tok_card_ok_001` | UNKNOWN, cardco charges 0; once the vendor is back to UP, reconcile gives FAILED `not_found_at_provider` (while it is still SLOW 2000 ms the status query itself times out and the payment stays UNKNOWN) |
| cardco DOWN | any | status query during reconcile | UNKNOWN `provider_down`: stays unresolved |

#### N-A3. Reconciling three payments in one call (min-age 0)

State: `PAY-000001` UNKNOWN (late card, vendor charged), `PAY-000002` PENDING (`never001@payplay`, vendor recorded success, callback lost), `PAY-000003`
UNKNOWN (timeout card, vendor never recorded). `POST /api/v1/admin/reconcile` PREDICTED: `examined 3`, `resolved 3`, `stillUnknown 0`, items
`PAY-000001 UNKNOWN to SUCCEEDED (vendor_approved)`, `PAY-000002 PENDING to SUCCEEDED (vendor_approved)`, `PAY-000003 UNKNOWN to FAILED
(not_found_at_provider)`, `ledgerMismatches` empty. Run it again: `examined 0` (nothing is PENDING or UNKNOWN any more). This assumes the three payments are
for different orders, which the order guard would otherwise have refused while the first was unresolved.

#### N-A4. Cost of the legacy timeout (S05-06 legacy part)

Legacy, `tok_card_late_001`, order O1: the vendor records 99900 with merchant reference `LEG-1`; the legacy timeout makes the payment FAILED. The customer
retries with a new key and `tok_card_ok_001`: merchant reference `LEG-2`, charged again. Vendor `charges` 2, `uniqueMerchantRefs` 2, total
`2 x 99900 = 199800` for one order, and the legacy engine shows two payments, one FAILED and one SUCCEEDED, with no mismatch detection (its `reconcile` returns an
empty report). The refactored engine on the same two requests: the first is UNKNOWN, the second is 409 `payment_in_progress`, vendor charges 1.

---

## 6. Production checklist (what PayPlay is NOT, so you know what to add)

| Area | What a real gateway needs | PayPlay today |
|---|---|---|
| Idempotency store | shared, durable, with a retention window and a unique constraint on `(scope, key)` | in-memory map, no expiry, one process (defects 1, 7) |
| Order invariant | a database constraint or a transactional guard across instances | a per-order lock in one JVM |
| Unknown outcomes | scheduled reconciliation, backoff, an alert on payments stuck in UNKNOWN beyond the provider's processing window | a manual admin endpoint (defect 4) |
| Webhooks | per-provider secrets, rotation, timestamp tolerance, bounded event-id store, retry-safe handler | one shared secret, no timestamp, unbounded set (defect 3) |
| Provider calls | timeouts, bounded concurrency (bulkhead), retry with backoff only for idempotent calls, circuit breaker | a timeout only; no bulkhead (defect 8); no retry or breaker by design |
| Events | an outbox or a queue for slow reactions | a synchronous bus (defect 11) |
| Payment scope | authorise then capture, multi-currency, chargebacks, fraud, 3-D Secure | one capture, INR (defect 5) |
| Secrets | a secret manager, per-operator identity for admin actions | files mode 600 and environment variables, one admin token (defects 10, 14) |
| Data | tokenisation, masking everywhere, retention rules | masked instrument only; fake data |
| Testing | provider sandbox contract tests, replay of recorded callbacks | simulators plus a shared contract suite |
| Observability | counters for unknown, failover, duplicates, listener failures; traces by payment id | `/lab/stats` (lab only) and `X-Request-Id` |

## 7. Anti-patterns

1. A `paid` boolean: it cannot say "I do not know".
2. Treating a timeout as a failure: the customer retries and pays twice.
3. Failing over after a timeout or any ambiguous answer.
4. A blind retry of a charge against a provider that is not idempotent by your reference (Walletly here).
5. Storing an error under an idempotency key: a transient fault is replayed for ever.
6. An idempotency key without a fingerprint: a reused key silently answers a different request.
7. A webhook handler without a signature check, without event-id dedupe, or that bypasses the state machine.
8. Answering a non-applicable but authentic webhook with a 4xx or 5xx: the provider retries for ever.
9. Holding a lock across a provider call on the CHARGE path (the refund lock is a documented exception, defect 18).
10. Turning an asynchronous confirmation into a long synchronous wait under load.
11. Putting critical work (the payment itself) in a listener: events are reactions.
12. Letting vendor types, status strings or exceptions leak above the adapter.
13. One implementation behind an interface that nobody fakes or extends (decoration, not design).
14. The same rule in two places (the legacy duplicated regular expressions; the three refund messages that exist twice, defect 20).
15. Floating-point money; logging an instrument; echoing an instrument in an error.
16. Copying the legacy engine: it is the anti-example and is kept lab-only on purpose (defect 6).

## 8. Failure-mode cheat sheet

| Symptom | Likely cause | Where to look | Fix |
|---|---|---|---|
| Payment FAILED right after a slow provider call | a timeout mapped to failure (the legacy engine) | `GET /lab/config.engine`; `failureCode` `provider_timeout` | use the refactored engine; model UNKNOWN |
| UNKNOWN does not clear | callback lost, vendor down, or `min-age-ms` larger than the payment's age | `POST /api/v1/admin/reconcile` report: `examined`, `stillUnknown` | reset the vendor mode to UP, lower `min-age-ms`, reconcile again |
| Vendor `charges` greater than `uniqueMerchantRefs` | a non-idempotent vendor (Walletly) called twice for one reference, or the legacy engine | `GET /lab/vendors` snapshot | the gateway claim must let one request through; check the engine |
| 409 `payment_in_progress` for a customer who was never charged | an earlier PENDING or UNKNOWN payment of the order | `GET /api/v1/payments?orderId=O1` | resolve it (webhook or reconcile) |
| 503 `request_in_progress` | the original request outlasted `idempotency.wait-ms` | timing of the first call, provider latency | retry the same key; raise `wait-ms` only after fixing latency |
| 202 PENDING for ever on UPI | the callback was lost (`never001@payplay`) or has not fired yet (`slow`) | `events`; `timeline` | reconcile |
| 401 `webhook_signature_invalid` | wrong secret, a changed body, upper-case hex, an old secret after a restart | file `.run/webhook-secret` (never print it) | sign the exact raw bytes with the current secret |
| `webhooks.rejected` rises | 400, 401 or 404 answers to callbacks (for example after a lab reset) | `/lab/stats?format=flat` | expected after `reset`; otherwise inspect the sender |
| `bus.listenerFailures` above 0 | the faulty listener is enabled or a listener has a bug | `/lab/config.faultyListener` | disable it; payments are unaffected by design |
| `/lab/**` answers 404 `not_found` | lab mode is off | `bash scripts/start.sh --lab` | start with `--lab` |
| 503 `admin_disabled` | no admin token reached the JVM | `.run/admin-token`, restart with `start.sh` | restart through the script |
| the application refuses to start | webhook secret blank or under 16 characters, `engine=legacy` without lab, bad provider name or range | the startup message (never contains a secret) | use `start.sh`, correct the option |
| `test.sh` reports skipped=2 | `UpiNetAdapterContractTest` skips two inherited tests by design (defect 21) | the surefire report | expected, not a failure |

## 9. Common mistakes

1. Reading `202` as an error. It means "created, not final".
2. Retrying an UNKNOWN payment with a NEW key. The order guard refuses (409 `payment_in_progress`); the right move is to wait or reconcile.
3. Asserting on the `message` text instead of the `error` code.
4. Believing "failover" is always resilience. It is safe only after NOT_PROCESSED.
5. Counting the 19 accepted state cells as the whole table. The contract is 19 accepted of 80; the other 61 are rejections that tests prove too.
6. Forgetting that a replay shows the CURRENT state of the payment, not a snapshot of the first answer.
7. Running a scenario against the wrong runtime (missing `--lab`, wrong engine). Scenarios exit 2 when the precondition is missing.
8. Putting the webhook secret or the admin token on a command line. They travel through environment variables, files with mode 600, `curl -K -` and `--secret-file` only.
9. Treating `changecost` output as a quality score. It is a text scan, indicative only.
10. Writing a result you did not see. Every number in these documents is PREDICTED until you ran the system and recorded it.

## 10. One-page summaries

### 10.1 The pattern map in eleven lines

Strategy: `MethodHandler`, `RoutingStrategy`, `FeePolicy`. Factory: `ProviderFactory`, `ProviderBlueprint`, `ProviderRegistry`, `PaymentStates`. Adapter:
four `*Adapter` over four vendors. Template Method: `AbstractProviderAdapter.charge`. Decorator: `TimeoutGuardProvider`, `MeteredProvider`. Observer:
`PaymentEventBus` plus four listeners. Builder: `ProviderCharge.builder()` (live), `PaymentRequest.builder()` (teaching artefact). State: `Payment` plus eight
state classes. Dependency Inversion: `port` package and `ArchitectureRulesTest`. SOLID and GRASP: the tables in [04-CONCEPTS.md](04-CONCEPTS.md). Evidence:
`GET /lab/patterns` (11 groups, every class `exists`), S05-11.

### 10.2 Idempotency in six lines

Key regex `^[A-Za-z0-9._-]{8,64}$` in `Idempotency-Key`. Claim `(scope, key, fingerprint)` atomically. Fresh creates; duplicates wait and replay (200 with
`Idempotent-Replay: true`). Same key, other body: 422. Never store an error: abandon on failure. The order guard (different keys, same order) is a second
layer: 409 `order_already_paid` or `payment_in_progress`. Walletly is not idempotent, so the gateway claim is the only protection.

### 10.3 Unknown outcomes in six lines

A timeout is not a failure. The guard says UNKNOWN; the state machine records it (202); the order guard blocks a second payment; no failover; the webhook or
`reconcile` resolves it by `queryStatus(paymentId)`: APPROVED to SUCCEEDED, DECLINED to DECLINED, no record to FAILED `not_found_at_provider`, still unsure
stays UNKNOWN. Compare ledgers with `ledgerMismatches`.

### 10.4 Webhooks in six lines

Signature (HMAC-SHA256 hex in `X-Provider-Signature`, constant-time compare) before anything else; strict shape; event-id dedupe per provider; provider must
match; the state machine decides (`applied`, `duplicate`, `ignored` with `provider_mismatch`, `already_applied` or `illegal_transition`); always 2xx for
authentic events; unbounded id set and shared secret are the known limits.

## 11. What this week does not teach

Retries with backoff, circuit breakers and bulkheads (a later week); durable idempotency across instances; authorisation and capture; multiple currencies;
chargebacks, fraud and 3-D Secure; real network failure modes and TLS to a vendor; scheduled reconciliation with alerting; asynchronous listeners. See
[17-VERIFICATION.md](17-VERIFICATION.md) section 8 for the numbered limits, and [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) for the way forward.

## 12. Revision summary

1. Patterns exist to make a change cheap and a rule single-sourced; each one in PayPlay names a class, a pain and a test.
2. Five provider outcomes; only NOT_PROCESSED may fail over; UNKNOWN never does.
3. Eight states, ten triggers, 19 accepted cells of 80; terminal: DECLINED, FAILED, REFUNDED.
4. 201 final, 202 not final, 200 replay with `Idempotent-Replay: true`.
5. Idempotency key plus fingerprint plus order guard: three layers for three mistakes.
6. Reconcile by asking the provider with the payment id; compare ledgers.
7. Webhooks: verify, validate, dedupe, let the state machine decide, answer 2xx.
8. `waitMs` is bounded (0..5000) and costs a held thread: Little's law.
9. `core` names no vendor; `ArchitectureRulesTest` keeps it that way; `changecost` shows `core_provider_mentions` 0 against a legacy number above 0.
10. Everything here is GENERATED / NOT EXECUTED: predicted, never measured.

## 13. Glossary

| Term | Meaning |
|---|---|
| Adapter | a class that converts a foreign interface into the one the client expects |
| Basis point | one hundredth of one percent; 200 bp is 2.00 percent |
| Blueprint | `ProviderBlueprint`, the one-class recipe the factory uses to create a provider |
| Claim | the atomic reservation of `(scope, key)` in `IdempotencyRegistry` |
| Decorator | a wrapper that implements the same interface and adds behaviour |
| Fingerprint | SHA-256 hex of the request's business fields, used to detect a reused key |
| Guard (timeout guard) | `TimeoutGuardProvider`: bounds each provider call and answers UNKNOWN on timeout |
| Idempotent | repeating the operation has the same effect as doing it once |
| Ledger | a party's own record of what money moved; the gateway and each vendor keep one |
| Merchant reference | the id the gateway sends to the vendor (the payment id) |
| NOT_PROCESSED | the provider certainly did nothing: the only outcome safe to fail over |
| Observer | subscribers receive events from a subject that does not know them |
| Order guard | the per-order check that refuses a second payment while one is paid or unresolved |
| Pure Fabrication | a class that exists for a technical need, not a business concept |
| Reconciliation | resolving PENDING or UNKNOWN payments by asking the provider, then comparing ledgers |
| State pattern | the object delegates behaviour to a state object that knows the legal transitions |
| Strategy | interchangeable algorithms behind one interface |
| Template Method | a fixed algorithm skeleton with overridable steps |
| UNKNOWN | the explicit status for "the outcome of the charge is not known" |
| Webhook | a callback the provider sends to the gateway; delivered at least once |

