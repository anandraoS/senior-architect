# 15 - Technical leadership (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. Nothing described here was run. Numbers are labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Measurement tables stay blank. This document never claims that a pattern, a library or an architecture "is better" without a stated criterion and a measurement that does not exist yet. The 27 known items (26 OPEN, 1 FIXED) are in [17-VERIFICATION.md](17-VERIFICATION.md) section 8 and are cited as "17 section 8 item N". The people and companies below are fictional, and so are the providers, cards, wallets and orders.

Week 05 is the week of the invariant: how a design that survives duplicates, timeouts, late callbacks and growth is explained, governed, reviewed and defended to people who do not read Java. Leading here means turning "do not charge twice" and "never say failed when you do not know" into rules that a team can check mechanically and that a product manager, a finance partner and an auditor can repeat. This file gives you the governance, the standards, the review templates and the dialogues. Related files: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [08-RUNBOOK.md](08-RUNBOOK.md), [13-QUESTIONS.md](13-QUESTIONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md) and the decision matrix in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

## 1. The cast and what each person needs

| Person (fictional) | Role | Needs from the payment gateway | Fears | What you give them |
|---|---|---|---|---|
| Ananya Iyer | Product manager, checkout | A checkout that never double-charges and never hangs | A shopper charged twice on launch day; a spinner that never ends | The idempotency promise in one sentence, and `waitMs` explained as "how long the page is willing to wait" |
| Ben Carvalho | Front-end lead, consumes the payment API | A stable contract and clear rules for retries | A retry that creates a second payment | The `Idempotency-Key` rule (one key per purchase attempt, reused on retry), 201/202/200 semantics, the error codes |
| Chidi Mensah | Finance and operations | Every rupee accounted for; a daily ledger that agrees with the providers | Money moved at a provider that the gateway does not know about | The UNKNOWN state, reconciliation, `ledgerMismatches`, and the honest limit that nothing runs on a schedule yet |
| Dara Lindqvist | SRE on call | A short runbook and honest dashboards | A page at 3 a.m. with no first command | [08-RUNBOOK.md](08-RUNBOOK.md), stable error codes, the lab counters as the metric names to build |
| Elif Demir | Security reviewer | Authenticated callbacks, no card data in logs, secrets off command lines | A forged webhook that marks an order paid; an instrument echoed in an error | HMAC verification, the strict webhook shape, secrets only in the environment, the honest gap list of [12-SECURITY.md](12-SECURITY.md) |
| Farid Haddad | Provider partnerships | A new provider onboarded without a rewrite | Six weeks of integration for a provider that is "just another API" | The onboarding standard of section 5 and the adapter contract tests |
| Gita Natarajan | Customer support lead | To tell a shopper what happened to a payment | "Failed" shown for a payment that actually succeeded | The status vocabulary, the payment event history (`GET /events`) and a script for UNKNOWN |
| Hugo Silva | Junior engineer on your team | A reason behind every rule | Being told "because I said so" | The ADR text, the review checklist, the exercises of section 11 |

Every rule below answers one of these fears. If a rule answers none, delete it.

## 2. What the contract is (and what it is not)

The PayPlay contract is six things. Anything else is an implementation detail that you may change without telling anyone.

| Part | Where it lives | Checked by | Owner |
|---|---|---|---|
| REST shapes, status codes (201 final, 202 non-final, 200 replay), error codes (37 stable codes counted in brief section 3.7, plus the framework-level `not_acceptable` and `request_error`, 17 section 8 item 15) | the `api` package and brief section 3 | `PaymentApiTest`, `RefundApiTest`, `WebhookApiTest`, `InputHardeningTest`, scenarios S05-02, S05-08, S05-09, S05-12 | API owner (you) |
| The idempotency rule: header `Idempotency-Key` matching `^[A-Za-z0-9._-]{8,64}$`, same key plus same fingerprint is a replay, same key plus another body is 422 `idempotency_key_reused`, errors are never stored | `IdempotencyRegistry`, `PaymentService.pay` | `IdempotencyTest`, `IdempotencyRegistryTest`, S05-03 | API owner |
| The payment state machine: 8 states, 10 triggers, 19 accepted cells of 80 | `domain.state` | `PaymentStateTableTest` (exhaustive over the table) | Domain owner |
| The port contract of a provider: `ChargePort`, `RefundPort`, `StatusPort`, and the meaning of the five outcomes APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN | `port` package | the shared contract test run once per adapter (`ProviderContractTest` and four subclasses) | Provider owner |
| The webhook contract: signature header, three-property body, results `applied`, `duplicate`, `ignored` | `WebhookProcessor` | `WebhookTest`, `WebhookApiTest`, S05-09 | API owner |
| Operational promises: port 20501, provider timeout 800 ms, idempotency wait 3000 ms, `waitMs` 0..5000, body limit 4096 bytes | [07-CONFIGURATION.md](07-CONFIGURATION.md) | review and the runbook | Service owner |

Not part of the contract (say this aloud to consumers so nobody builds on it): the text of `message` in an error body, property order inside JSON beyond the documented shape, the exact value of `X-Request-Id` when the client sent none, the numbering of payment ids beyond the documented `PAY-` plus six digits format, the `fee` shown in a payment after a failover (it stays that of the first candidate: a documented simplification), and everything under `/lab/` (it exists only when lab mode is on and is for study).

Two rules make the contract enforceable:

1. A rule that is not checked by a machine is a hope. Each row names the check. If you add a promise, add its check in the same change. The dependency rules of the design are checked by `ArchitectureRulesTest` (7 tests, plain JUnit reading `src/main/java`), not by a wiki page.
2. A rule that cannot fail is worthless. The state table test fails if one of the 80 cells changes; the contract test fails if an adapter translates a failure differently from its siblings.

## 3. Change governance

### 3.1 Roles

- API owner: decides what enters the REST and webhook contract and signs every change to it. One named person, one named deputy.
- Domain owner: owns the state table, the money rules and the invariants (one live payment per order, refund total never above the amount).
- Provider owner: owns the port contract and the provider onboarding standard.
- Reviewer: any engineer who did not write the change; checks it against the checklist of section 3.4.
- Release owner: confirms that the architecture test, the state table test and the scenarios that touch the area ran in the build that is released.

### 3.2 The change process, in six steps

1. Proposal: a short note with the change, the motivation, the consumers affected (shop, merchant tools, finance exports, providers), the classification (section 3.3) and the rollback plan.
2. Classification: additive, risky or breaking.
3. Contract first: write the new rule or table cell in the brief or ADR, then the test that will prove it.
4. Implementation behind the contract, with the smallest possible diff in `core` (a good change adds a class and edits one registration line; see section 4).
5. Mechanical checks: architecture test, state table test, provider contract tests, the scenarios that touch the area.
6. Release note, one line per contract change, sent to the consumers' representatives.

### 3.3 Classifying a change (PayPlay examples)

| Change | Class | Why | What to do |
|---|---|---|---|
| Add a provider (a new `ProviderBlueprint` plus adapter and vendor) | Additive | The core does not change; it is registered through `payplay.providers.enabled` | Run the contract tests, scenario S05-01 shape; document its fee text and its outcome mapping |
| Add a payment method (a new `MethodHandler`, a `PaymentMethod` constant, an instrument grammar, at least one capable provider) | Additive but wider | One enum constant, one handler, one registration in `MethodHandlers`, and at least one provider declaring the method; the state machine does not change | Update the instrument rules in the contract and the masking rule; check logs do not capture the instrument |
| Add a routing mode | Additive | `RoutingMode`, one strategy, one line in `SwitchableRouting` | Document which outcome triggers a second candidate (only NOT_PROCESSED) |
| Add a fee policy | Additive | One `FeePolicy` implementation; integer arithmetic, rounded down | Finance reviews the rounding rule |
| Add a webhook event kind | Risky | The strict body parser lists exactly three events; a new kind needs a trigger mapping and a state-table check | Decide the trigger, extend `PaymentStateTableTest`, announce to providers |
| Add a new payment state or trigger | Breaking for the table | The table is 8 x 10; a new row or column changes every reader of the table and the receipt rule | ADR, update `PaymentStateTableTest`, `PaymentStatus.settled()` and `terminal()`, the event views |
| Make a transition accepted that was rejected (say, FAILED to SUCCEEDED) | Breaking and dangerous | A terminal state is a promise to the shop and to finance | Needs the domain owner and finance |
| Add an optional request property on `POST /api/v1/payments` | Breaking for old servers | The strict reader rejects unknown properties with 400 `invalid_request` | Roll the server first, then the clients |
| Add a new error code to an existing endpoint | Risky | Clients with an exhaustive switch fail | Announce; document the default branch rule |
| Change the text of an error `message` | Not a contract change | Documented as not part of the contract | Free to change; do not echo instruments |
| Raise `waitMs` above 5000 | Risky for capacity | A held request thread per waiting payment (section 2 of [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)) | Capacity review and gateway timeout review |
| Change the idempotency fingerprint inputs | Breaking | A replay of an older request would no longer match | Version the fingerprint or accept both for a window |
| Change `payplay.provider.timeout-ms` | Operational | Moves requests between 201 and 202 UNKNOWN | Communicate to support and finance; the reconciliation volume changes |
| Make failover happen after UNKNOWN | Forbidden | A second provider could charge twice (ADR-013) | Refuse; offer reconciliation first |

A short rule of thumb: never charge without an idempotency key, never fail over after UNKNOWN, never overwrite a status without the table, never put money in a floating-point number, never echo an instrument. Everything else is a conversation.

### 3.4 Review checklist for a payment change

1. Does the change keep the money in `long` minor units, INR only (ADR-002), with integer arithmetic?
2. Does every new provider outcome map to exactly one of the five outcomes, and does the adapter distinguish "certainly nothing happened" (NOT_PROCESSED) from "may have happened" (UNKNOWN)?
3. Does a new write path accept an idempotency key, claim it before any side effect, and complete or abandon the claim in a `finally`?
4. Does a new state change go through the state table (`Payment.apply`) and publish `payment.state_changed` exactly once?
5. Does the new code import a vendor class from `core` or `api`? (`ArchitectureRulesTest` must still pass.)
6. Does a new listener do anything slow, blocking or remote? (It runs on the payment's thread: 17 section 8 item 11.)
7. Is a secret ever logged, echoed or placed on a command line?
8. Is there a test for the boundary and for the value just outside it?
9. Is there a rollback that needs nobody outside the team to act?
10. Is the release note one line per contract change?

## 4. Pattern governance: when a pattern earns its place

Week 05 shows eleven pattern groups in code because the week is a study (known defect, 17 section 8 item 13). In a real small gateway several of them would be over-engineering. A leader's job is to say which, and to keep the team from copying the density. The rule: a pattern is accepted when it removes a named cost that has been observed or can be demonstrated, and rejected when it only decorates.

| Pattern or principle | Class that shows it | The named cost it removes | Accept when | Reject when |
|---|---|---|---|---|
| Strategy (payment method) | `MethodHandler`, `CardHandler`, `UpiHandler`, `WalletHandler`, `MethodHandlers` | an `if/else if` per method in every place that validates, masks or routes (the legacy `pay` method has it three times in one method) | a third method exists, or two places branch on the method | one method, no plan for another |
| Strategy (routing, fee) | `RoutingStrategy` with three implementations and `SwitchableRouting`; `FeePolicy` with `FlatFee` and `PercentFee` | changing routing or fees by editing orchestration code | routing or fees change more often than releases, or finance needs a different rule per provider | one provider only |
| Factory and registry | `ProviderFactory`, `ProviderBlueprint`, `ProviderRegistry` | a central `switch` on provider names that every new provider edits | providers are added by different people or enabled per environment | two fixed providers forever; a plain map is enough |
| Adapter | `CardCoAdapter`, `UpiNetAdapter`, `WalletlyAdapter`, `ZenPayAdapter` over four deliberately different vendor APIs | the core knowing vendor vocabulary (response code `00` or `51`, exceptions, status strings) | any real provider integration | never; an adapter is the minimum for an external API |
| Template Method | `AbstractProviderAdapter` with `final charge` | each adapter translating failures its own way (Liskov) | at least three adapters share one failure policy | one adapter; use a plain class |
| Decorator | `TimeoutGuardProvider`, `MeteredProvider` | timeout and metrics code copied into every adapter | a cross-cutting concern applies to every provider | a concern that is specific to one provider |
| Observer | `PaymentEventBus` and four listeners | the orchestration calling receipts, audit and counters directly | the number of reactions grows, or reactions belong to other teams | one reaction and it will stay one; a method call is simpler |
| Builder | `PaymentRequest.builder()`, `ProviderCharge.builder()` | long constructors with positional arguments of the same type (String, long) | six or more fields of similar types | few fields; a record is enough (this is the weakest justification in the code) |
| State | `domain.state` | a status `String` that anything overwrites (legacy) and scattered `if (status == ...)` | there is a lifecycle with rules that must be tested exhaustively | two states |
| Dependency Inversion with ports | `ChargePort`, `RefundPort`, `StatusPort`, `PaymentProvider`, `PaymentFacade` | the core importing vendor classes; the web layer importing the engine | always at an external boundary | inside one team's private helper |
| Pure Fabrication | `IdempotencyRegistry`, `PaymentStore` | persistence and duplicate handling leaking into the domain | a technical need with no business concept | when a domain object can own the rule |

Governance rule: every pattern in the code is listed in `GET /lab/patterns` with `"exists":true`, and scenario S05-11 checks that the listed classes exist. The list is documentation that cannot rot silently. In a product, replace that scenario by the architecture test and drop the catalogue.

How to challenge a pattern in review (questions to ask, in order): which change did this make cheaper, and can I show it (the lab `changecost` command counts provider mentions in core versus legacy as an indication, not as a quality metric); which test would fail if someone undid it; what does it cost a new reader (count the files they must open to follow one payment); is there a simpler construct (a lambda, a record, a map) that gives the same protection.

## 5. Provider onboarding standard

A provider is not "an HTTP client". Before a new adapter is merged, the provider owner fills this checklist with the provider's documentation (ASSUMPTION: the real documentation is read; the lab invents its vendors).

| # | Question | Where the answer lives in code | Failure if wrong |
|---|---|---|---|
| 1 | Which payment methods does it serve? | `ProviderCapabilities.methods()` | routing offers it a method it cannot do: 422 `provider_not_capable` |
| 2 | Does it deduplicate by our merchant reference? | the adapter's vendor call; the gateway uses the payment id as `merchantRef` | duplicates charge twice (Walletly in the lab does NOT deduplicate; only the gateway's key protects) |
| 3 | Which failures prove nothing was processed (connection refused before sending)? | `isConnectionFailure` hook | wrongly NOT_PROCESSED: a failover charges twice |
| 4 | Which failures leave the outcome ambiguous (timeout after sending, a 5xx after sending)? | `UNKNOWN` mapping and the timeout guard | wrongly NOT_PROCESSED or FAILED: a customer retry charges twice |
| 5 | Is the provider asynchronous? How does it call back and how is the callback signed? | `ProviderCapabilities.asynchronous()`, `WebhookEmitter`, `WebhookSigner` | a payment stays PENDING; a forged callback marks it paid |
| 6 | Can we ask the provider afterwards what happened to a merchant reference? | `StatusPort.queryStatus` | UNKNOWN payments can never be resolved |
| 7 | What does a refund need (the original reference, a refund reference, partial amounts)? | `RefundPort`, `refundRef` | a retried refund refunds twice |
| 8 | What is its fee rule and rounding? | `FeePolicy` | finance does not match the settlement report |
| 9 | What are its rate limits and its own timeouts? | the guard budget, a future bulkhead (not built: 17 section 8 item 8) | one slow provider exhausts the pool |
| 10 | Does the shared contract test pass for the adapter? | `ProviderContractTest` subclass with the 14 inherited tests | the adapter breaks Liskov |

The standard is short because the pattern does the heavy lifting: the shared `final charge` skeleton in `AbstractProviderAdapter` means a new adapter writes only the six abstract hooks (`toVendorRequest`, `callVendor`, `translate`, `executeRefund`, `executeQuery`, `isConnectionFailure`) and cannot skip the failure translation, because `charge`, `refund` and `queryStatus` are `final` in the base class.

## 6. Timeout, retry and failover standards across teams

### 6.1 The standard (what every team agrees to)

1. Every provider call has a bound: `payplay.provider.timeout-ms`, default 800 ms (range 1 to 10000), applied by the guard to `charge`, `refund` and `queryStatus` alike. An expired bound is UNKNOWN, never FAILED.
2. UNKNOWN is a state, not an error. It is visible to the shop (202 with status UNKNOWN), it blocks a second payment for the order (409 `payment_in_progress`) and it is resolved by a provider callback or by reconciliation, never by a customer retry with a new key.
3. A retry of a payment request reuses the same `Idempotency-Key`. A client that creates a new key per retry is treated as a new purchase attempt and is protected only by the per-order guard.
4. Failover happens only for NOT_PROCESSED, only with routing mode FAILOVER (or a configuration that offers a second candidate), and never after UNKNOWN or a decline.
5. A bounded wait (`waitMs`, 0 to 5000) is a request-level choice that holds a request thread; use it only for flows that must answer synchronously, and prefer 202 plus a status check or a callback elsewhere.
6. Retries and circuit breakers are not part of the gateway today (ADR-013). Whoever adds them must put them inside the idempotency protocol and must not retry a charge whose outcome was UNKNOWN.
7. Callbacks are acknowledged with 2xx whenever they are authentic, even if nothing was applied, so the provider stops retrying; a non-2xx is only for a bad signature, a malformed body, an unknown provider or an unknown payment.

### 6.2 Standard timeout table to publish (ILLUSTRATIVE values, to be replaced by your own measurements)

| Layer | Setting | Value here | Rule |
|---|---|---|---|
| Shop client | request timeout | ASSUMPTION 10 s | longer than everything below |
| Gateway or load balancer | request timeout | ASSUMPTION 8 s | greater than `waitMs` plus the provider budget plus a reserve |
| Payment service | `waitMs` | 0 default, 5000 maximum | chosen per request |
| Provider call | `payplay.provider.timeout-ms` | 800 ms default | the cause of UNKNOWN |
| Duplicate wait | `payplay.idempotency.wait-ms` | 3000 ms default | longer than the longest charge call (the original completes its claim before it waits for a confirmation) |
| Reconciliation minimum age | `payplay.reconcile.min-age-ms` | 0 default | raise it in production so that a payment that a callback is about to resolve is not queried too early (ASSUMPTION: a few seconds) |

### 6.3 Worked example: choosing `waitMs` for a new screen

Ananya wants a "payment received" page without a polling spinner for UPI. The page can wait 4 s before it feels broken (ASSUMPTION).

1. The simulated UPI confirmation takes 200 ms (`ok`) or 1500 ms (`slow`); a real UPI approval depends on a person unlocking a phone and is outside the system's control (UNVERIFIED).
2. If the page asks for `waitMs=3000`, requests that are approved within 3 s answer 201 SUCCEEDED; the rest answer 202 PENDING and the page must continue to poll or listen. A page that only handles 201 is wrong for the rest.
3. Every waiting request holds a request thread for up to 3 s: at 40 UPI payments per second that is about 120 threads held (ILLUSTRATIVE, Little's law), which is why [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) treats `waitMs` as the first capacity lever.
4. Decision for the review: use `waitMs` of 1500 to 2000 for a first version, with a polling fallback of 2 s intervals up to a minute; measure the share of 202 answers and revisit.

### 6.4 Review questions for a team that wants a different number

1. Which user-visible behaviour does the new timeout protect or improve?
2. What happens to the payment if the caller gives up?
3. What is the retry policy, under which key, and does it fit inside the gateway timeout?
4. Where does the provider's own latency distribution come from (a sandbox is not production)?
5. Which outer timeout must change as a consequence?

## 7. Runbook ownership

### 7.1 Principles

- The runbook lives next to the code and is tested by the scenarios ([08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md)).
- Every alert names a first command and an owner.
- A payment in UNKNOWN has an owner (operations, with finance informed), a service level (ILLUSTRATIVE: resolve within 15 minutes of detection) and a dashboard, because a payment in UNKNOWN blocks an order and may hold a shopper's money.
- A restart is never the first action: it forgets payments, idempotency keys and event ids (17 section 8 item 1), which is the worst thing to do while payments are UNKNOWN.

### 7.2 Ownership table

| Area | Owner | First command | Escalation |
|---|---|---|---|
| Gateway availability | SRE | `bash scripts/health.sh`, then the lab counters | service owner |
| Provider health (outcome counters, failover rate) | Provider owner | `GET /lab/stats?format=flat`, filter `providers` | provider's support contact |
| UNKNOWN and PENDING payments | Operations | `POST /api/v1/admin/reconcile` (token from `.run/admin-token`, never on a command line) | finance, provider owner |
| Webhook rejections | Security and API owner | `webhooks.rejected` counter, signature check | provider's integration contact |
| Refund problems | Operations and finance | `GET /api/v1/payments/{id}` and `/events` | provider owner |
| Contract questions from shops | API owner | the contract table of section 2 | product |

### 7.3 Escalation ladder (template)

| Minute | Action | Who |
|---|---|---|
| 0 | Alert fires; acknowledge; run the first command | on-call SRE |
| 10 | Classify: gateway, provider, callback, data; page the owner | on-call SRE |
| 20 | Customer-facing message if shoppers are affected (section 12) | support lead with product |
| 30 | Finance informed if any payment is UNKNOWN or a ledger mismatch exists | operations |
| 60 | Incident commander named; timeline recorded | engineering manager |

### 7.4 Ownership boundaries that cause trouble

1. "The provider owns the truth": true for money, false for the shopper's experience. The gateway owns the answer it gave; UNKNOWN is the honest answer.
2. "Finance owns reconciliation": finance owns the report, engineering owns the process that makes UNKNOWN payments resolve. Write both down.
3. "Support can retry the payment for the shopper": only with the same key and after the status is known. Give support the status vocabulary, not a retry button.
4. "Security owns the webhook secret": security owns the policy; the on-call needs a rotation procedure that works at night.

## 8. Communicating trade-offs

### 8.1 A template that works

1. The decision in one sentence, in the other person's vocabulary.
2. What they gain, in their unit (shoppers, rupees, support tickets, audit findings).
3. What it costs, in their unit.
4. What you do not know yet (UNVERIFIED) and how you will find out.
5. The condition that would reverse the decision.
6. What you need from them, with a date.

### 8.2 Dialogue with the product manager (the spinner and `waitMs`)

Ananya: "Why can't the page just wait until UPI confirms?"

You: "It can wait, for a bounded time you choose, up to five seconds. Waiting holds one of our request threads per shopper, so the longer the wait and the more shoppers, the sooner we run out. In the lab the confirmation takes 200 milliseconds or 1.5 seconds; in real life a person has to approve on a phone, and I do not know how long that takes until we measure it. So the page asks for two seconds, and when we have not heard back it shows 'confirming your payment' and keeps checking. The reversal condition is simple: if more than, say, one in ten payments need the fallback, we change the wait or the screen." The numbers in this dialogue are ILLUSTRATIVE.

### 8.3 Dialogue with finance (why a payment is "unknown")

Chidi: "A payment that is neither paid nor failed is unacceptable. Make it fail."

You: "If we mark it failed and the provider actually charged the shopper, the shopper pays again and you carry two charges. The old version of the gateway did exactly that: it called a timeout a failure, and in the lab we can show the shopper being charged twice for one order. 'Unknown' means: the provider did not answer in time, so we do not claim anything; the order is locked against a second payment, and we ask the provider what happened using the same reference. That check exists today as a button an operator presses; I recommend a schedule every few minutes with an alert for anything older than fifteen, and that is the next piece of work (17 section 8 item 4). What I need from you: the maximum time an unresolved payment may stay open."

### 8.4 Dialogue with security (the webhook and the lab endpoints)

Elif: "A callback endpoint on the internet that changes payment state: why should I accept it?"

You: "Every callback must carry a signature that only the provider and we can compute, computed over the exact bytes we receive, compared in constant time, before we parse anything. A duplicate is recognised by its event id and answered without changing anything. A callback that is authentic but makes no sense for the payment's state is acknowledged and recorded, never applied, because the state table does not allow it. The gaps, which I list rather than hide: one secret shared by all providers, no timestamp window, and an event-id store that grows without bound (17 section 8 item 3). The lab endpoints exist only with an explicit flag, loopback only and without a token; they must never be deployed (17 section 8 item 12)."

### 8.5 Dialogue with a provider partner (retries and callbacks)

Farid (relaying the provider): "Our system retries callbacks for 24 hours on any non-2xx."

You: "Then our rule is that every authentic callback gets 2xx, including ones we ignore, so you stop retrying; only a bad signature, an unknown reference or a malformed body gets a 4xx. In return we need each callback to carry a unique event id and the merchant reference we sent; and we need a status query by merchant reference so that we can resolve a payment when a callback is lost." Reversal: if the provider cannot supply a status query, UNKNOWN payments cannot be resolved automatically and the provider is not acceptable for card traffic.

### 8.6 Dialogue with SRE (alert design)

Dara: "Which alerts do I set?"

You: "Four. Payments in UNKNOWN or PENDING older than your threshold; failover events per minute above a baseline; webhook rejections above a baseline (forged or mis-signed); request threads in flight near the pool size. I would not alert on declines: a decline is a normal business answer, and the gateway returns 201 with status DECLINED. Every alert gets a first command from the runbook." Thresholds are ILLUSTRATIVE until measured.

### 8.7 Dialogue with a junior engineer (why 19 accepted cells out of 80)

Hugo: "Why not let a payment go back to PENDING if the provider asks us to retry?"

You: "Because the table is a promise: a payment that finished stays finished, and the only way out of UNKNOWN is a fact from the provider. `PaymentStateTableTest` checks all 80 combinations of 8 states and 10 triggers, so a change to a single cell fails a test and starts a conversation with the domain owner. If you think a cell should change, bring me the real-world case that the current table gets wrong."

### 8.8 Communicating uncertainty

Say what is known (read from the code), what is predicted (reasoned, not run), what is unverified (a framework behaviour or a cloud property) and what you will do to find out. Never say "it works": say "the test is written and predicted to pass; nobody has run it". That sentence is true today for all of Week 05.

## 9. Delegation and estimation

### 9.1 Work packages for a team of four (ILLUSTRATIVE, each with an owner role, an input, an output and an acceptance check)

| Package | Owner role | Input | Output | Acceptance check |
|---|---|---|---|---|
| WP-1 durable store | Backend engineer | the in-memory `PaymentStore` and the state table | relational schema with unique keys and compare-and-set | `PaymentStateTableTest` unchanged and green; a new store contract test; S05-03 on two instances |
| WP-2 outbox and broker | Backend engineer | `Transitions` and `PaymentEventBus` | an outbox table written in the payment transaction; a relay; idempotent consumers | no lost event after a kill between commit and publish; receipt count stays one |
| WP-3 scheduled reconciliation | Backend engineer with finance | `Reconciler` | a scheduler with backoff, age threshold and alert | S05-05 behaviour without the admin call; no overlapping runs |
| WP-4 provider onboarding | Provider owner | the standard of section 5 | a real adapter plus sandbox contract tests | the 14 contract tests plus provider-specific ones |
| WP-5 webhook hardening | Security-minded engineer | `WebhookProcessor` | per-provider secrets, rotation window, timestamp and replay window, bounded event-id store | S05-09 still green; new tests for rotation and replay |
| WP-6 observability | SRE | the lab counters | metrics, dashboards, alerts, traces keyed by payment id | alert drills against fault injection in staging |
| WP-7 strangler routing | Tech lead | `PaymentFacade` and the legacy engine | a router that sends a percentage of traffic to the refactored engine with shadow comparison | S05-06 outcomes on both paths; rollback by configuration |

Delegation rules: give an owner the outcome and the acceptance check, not the implementation; keep the state table, the money rules and the idempotency protocol under the domain owner's review; do not parallelise WP-1 and WP-2 across different people without agreeing the transaction boundary first.

### 9.2 Estimation (ILLUSTRATIVE person-days; ASSUMPTION: one engineer who knows the code, no external dependencies)

| Work | Estimate | Main uncertainty |
|---|---|---|
| New provider adapter against a documented sandbox | 5 to 8 days | the provider's failure semantics (NOT_PROCESSED versus UNKNOWN) and their sandbox quality |
| New payment method | 3 to 5 days | the instrument grammar, masking rule and compliance review |
| Durable store with unique keys | 8 to 12 days | migration of the idempotency semantics and test data |
| Outbox and broker | 8 to 10 days | consumer idempotency and operational ownership of the broker |
| Scheduled reconciliation | 4 to 6 days | provider rate limits, alerting thresholds |
| Webhook hardening | 4 to 6 days | provider support for per-provider secrets and timestamps |
| Observability set | 5 to 8 days | existing platform standards |

Add a review and test allowance of at least a third. These numbers are not measurements and not benchmarks; replace them with your team's history.

## 10. Risk register

| ID | Risk | Likelihood (ESTIMATE) | Impact | Mitigation | Evidence in this repository |
|---|---|---|---|---|---|
| R-01 | A second gateway instance is started with in-memory idempotency: the same key charges twice | Medium once scaled | High | shared store before any second instance (WP-1); until then one instance only | 17 section 8 items 1 and 7; S05-03 shows one instance only |
| R-02 | Payments stay UNKNOWN because reconciliation is manual | High | High (blocked orders, money in limbo) | scheduler and alert (WP-3) | 17 section 8 item 4; S05-05 |
| R-03 | A provider error is wrongly classified NOT_PROCESSED and a failover double-charges | Low with review | Very high | onboarding standard question 3 and 4, contract tests, FAILOVER off by default | ADR-013; S05-04 |
| R-04 | A forged or replayed callback changes a payment | Low | High | HMAC check, state table, event ids; add timestamps and per-provider secrets (WP-5) | 17 section 8 item 3; S05-09 |
| R-05 | A slow listener slows every payment | Medium when a team adds a remote call | Medium to High | rule: listeners are local and fast; move slow work behind a broker (WP-2) | 17 section 8 item 11; S05-10 shows only the failure side |
| R-06 | A slow provider accumulates abandoned calls | Medium | Medium | bulkhead per provider (not built) | 17 section 8 item 8 |
| R-07 | The lab endpoints or the legacy engine reach a shared environment | Low | High | startup refuses legacy without lab; deployable without lab code | ADR-015, ADR-016; `StartupChecksTest` |
| R-08 | Secrets visible through process environment | Certain locally | Low locally, High in shared systems | secret store with injected files or workload identity | 17 section 8 item 14 |
| R-09 | Pattern density copied into production code as ceremony | Medium | Low to Medium (cost of change) | section 4 of this file | 17 section 8 item 13 |
| R-10 | Gateway or client timeout shorter than `waitMs` plus the provider budget | Medium | Medium (unknown outcomes created by the platform) | the timeout table of section 6.2 and a review at every change | [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section 5 |
| R-11 | A false ledger mismatch under a degraded provider triggers a manual refund of a good payment | Low | Medium | treat mismatch lines as leads, not verdicts | 17 section 8 item 16 |
| R-12 | Over-refund through a race or a retry | Low in the refactored engine | High | per-payment refund lock, refund id reuse per key, vendor dedupe by refund reference | S05-08; legacy engine over-refunds by design |

## 11. Code review for payment changes

### 11.1 Checklist

Use section 3.4 and add: does the diff touch `core` and mention a provider name (it should not: the lab `changecost` command reports `core_provider_mentions`, PREDICTED 0 and `core_vendor_imports` PREDICTED 0)? Does a new test have a "Proves:" comment saying which rule it proves? Does a new scenario restore the default runtime in its EXIT trap?

### 11.2 Exercises (find the defect in each fragment; the answers follow)

Fragment A (a new failover rule):

```java
for (PaymentProvider p : candidates) {
    ProviderResult r = p.charge(request);
    if (r.outcome() == Outcome.NOT_PROCESSED || r.outcome() == Outcome.UNKNOWN) {
        continue;            // try the next provider
    }
    applyOutcome(payment, r);
    return;
}
```

Fragment B (client code in the shop):

```java
for (int attempt = 0; attempt < 3; attempt++) {
    String key = UUID.randomUUID().toString();   // a new key on every retry
    response = post("/api/v1/payments", key, body);
}
```

Fragment C (a new listener):

```java
public void onEvent(PaymentDomainEvent e) {
    httpClient.post("https://crm.example.invalid/notify", e);   // no timeout set
}
```

Fragment D (a new method added to the orchestration):

```java
if (method == PaymentMethod.CARD) { fee = amount * 0.02; }
else if (method == PaymentMethod.UPI) { fee = 0; }
```

Fragment E (a webhook shortcut):

```java
Payment p = store.find(ref);
transitions.apply(p, PROVIDER_SUCCESS, "webhook", null);   // verify the signature later, in a filter
if (!signature.equals(expected)) { return 401; }
```

Fragment F (a status shortcut for support):

```java
payment.status = "SUCCEEDED";     // support wants to fix a stuck payment by hand
```

Answers.

A: UNKNOWN must never continue to the next provider: the first provider may have charged. Only NOT_PROCESSED may continue (ADR-013; `FailoverTest.anUnknownOutcomeNeverFailsOver`). Also a DECLINED must not continue.

B: A key created inside the retry loop gives each retry a new purchase attempt; only the per-order guard remains and the first attempt that is UNKNOWN will answer 409 `payment_in_progress` to the retries. The key must be created once per purchase attempt and reused on every retry of that attempt.

C: A listener runs on the payment's thread (and, for UPI, on the single scheduler thread of the simulator): a call without a timeout can hold every payment. Exceptions are isolated, slowness is not (17 section 8 item 11). Move the remote call behind a broker or a queue and keep the listener local.

D: A branch per method in the orchestration is exactly the legacy defect: the `MethodHandler` and `FeePolicy` strategies exist to avoid it; a `double` for money loses the contract of integer minor units rounded down (`PercentFee` uses integer arithmetic and `Locale.ROOT` for text).

E: State is changed before the signature is verified, and `equals` is not constant time. Authenticate first (HMAC over the raw bytes, `MessageDigest.isEqual`), then parse, then apply (`WebhookProcessor.process` order).

F: Overwriting a status bypasses the state table, the audit event and the receipt rule, and leaves the provider's ledger unexplained. The only legitimate ways out of PENDING or UNKNOWN are a provider fact (callback) or reconciliation.

## 12. Incident communication

### 12.1 Structure of a status message

Impact (who, what), what we know, what we do not know yet, what we are doing, what you should do, next update time. Use the status vocabulary: "paid", "declined", "not completed", "being confirmed". Never write "failed" for a payment whose state is UNKNOWN.

### 12.2 Example for a provider outage (fictional, ILLUSTRATIVE times)

"14:10 Card payments through one provider are failing at the connection stage. Payments that fail at this stage were not charged; shoppers may retry. Some card payments are 'being confirmed' because the provider did not answer in time: please do not retry those, they will be resolved automatically or by our team. Next update 14:40."

### 12.3 Example internal update

"14:12 provider cardco: DOWN since 14:07 (`providers` counters show notProcessed rising, no unknown). Routing is BY_METHOD so card payments fail fast with `provider_down`; FAILOVER is not enabled. 3 payments are UNKNOWN (late answers before the outage). Action: reconcile now; hold the decision on switching routing until the provider owner confirms error classification. Owner: operations. Next update 14:30."

### 12.4 After the incident

Blameless review within five working days: timeline, what the gateway knew and when, which payments were UNKNOWN and how long each stayed so, ledger mismatches, customer impact, what the runbook missed, and one change that would have shortened detection. Record decisions in an ADR where a rule changed.

## 13. Mentoring prompts

1. "Walk me through what happens when the provider takes 1.5 seconds and our timeout is 800 ms. Which states does the payment visit, and why is the shopper not charged twice if they press pay again?"
2. "Why does the idempotency claim happen after validation but before the order guard?" (A validation error must not burn a key; a guard failure abandons it.)
3. "Where could you add a fourth payment method, and which classes would you not need to touch?"
4. "A listener throws: what does the shopper see? A listener sleeps for ten seconds: what does the shopper see?"
5. "Why is the refund lock held across the provider call, and what does that cost?" (17 section 8 item 18.)
6. "What would you have to change to run two instances?" (Everything in `core` that is an in-memory map or a monitor.)
7. "Draw the sequence for a lost callback and say how it ends."

## 14. Team working agreement (template)

1. A payment path without an idempotency key does not merge.
2. A change in `domain.state` comes with a change in `PaymentStateTableTest` and a domain owner review.
3. `core` never imports a vendor, a web class or the lab; `ArchitectureRulesTest` is not edited to make a change pass.
4. Every provider failure is classified NOT_PROCESSED or UNKNOWN in writing before the adapter is merged.
5. A new listener is local, fast and failure-isolated, or it goes behind a broker.
6. Money is `long` minor units; text formatting uses `Locale.ROOT`.
7. No secret in code, logs, tests or command lines; tests generate random secrets.
8. Every scenario that restarts the application restores the default runtime.
9. Numbers are PREDICTED until measured, and the measurement table stays blank until a person fills it.

## 15. How to use this file in the week

Day 1 and 2 of [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md): read sections 1, 2 and 4 and rehearse the dialogue of 8.3 aloud. Day 3 and 4: apply the checklist of 3.4 to the legacy engine and write down every finding (there are ten deliberate defects in its class comment). Day 5: do the exercises of 11.2 without reading the answers. Day 6: write a one-page decision defence for one ADR in [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) format.

### One-line defences (practice aloud)

- "A timeout is not a failure: it is the absence of knowledge, and we model it as a state."
- "We fail over only when the provider certainly did nothing; otherwise we ask it later."
- "Duplicates are protected by the key, the order guard and the provider reference: three layers, each with a different failure mode."
- "The core cannot name a vendor, and a test reads the imports to prove it."
- "The callback is authenticated before it is parsed, deduplicated before it is applied and acknowledged even when ignored."
- "A listener may fail; it may not break a payment. It may not be slow either, and today nothing stops that."
- "The legacy engine is kept so that the price of its design is a number, not an opinion."
