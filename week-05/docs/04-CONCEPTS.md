# 04 - Concepts (Week 05, PayPlay study guide)

Status: GENERATED / NOT EXECUTED. This is a study guide. Every number below is hand-computed from the code or ILLUSTRATIVE; nothing was compiled,
started, tested or measured. Anything that depends on how Spring Boot 4, Spring 7, Tomcat 11, Jackson 3 or a macOS tool behaves is marked UNVERIFIED
or "verify on the Mac" with a check ID from [17 Verification](17-VERIFICATION.md). No test result is claimed: where a test class is named it is
PREDICTED to pass, with the reasoning, and the document says when the prediction would be wrong.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) | [05 Notes](05-NOTES.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [12 Security](12-SECURITY.md) |
[13 Questions](13-QUESTIONS.md) | [16 Daily lessons](16-DAILY-LESSONS.md) | [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) |
[22 Decision defence](22-DECISION-DEFENSE.md) | [ADR index](adr/README.md) | [Architecture catalog](../../00-foundation/ARCHITECTURE_CATALOG.md)

## How to use this guide

Each concept has up to five layers. Read them in order the first time; later jump to the layer you need.

| Layer | Purpose |
|---|---|
| In a kid's words | An everyday picture so the idea sticks before the vocabulary arrives |
| The pain | What goes wrong in the coupled baseline (`legacy.LegacyPaymentProcessor`) without the idea |
| Precisely | The accurate technical statement, with the terms an interviewer expects |
| In PayPlay | The exact class in this repository, with the test or scenario that exercises it |
| When NOT to use it | The honest limit: where the idea becomes over-engineering (known defect 13, see [17 Verification](17-VERIFICATION.md) section 8 item 13) |

The guide has three tiers. Each tier ends with worked examples (at least two per tier, here five each) that you can redo by hand. A hand-computed
example is labelled ILLUSTRATIVE; an example that needs the running system tells you which script to run on the Mac, and any measurement table
is left BLANK for you to fill in.

| Tier | You can already | Concepts | Worked examples |
|---|---|---|---|
| Beginner | Read a Java class and call a URL with `curl` | Coupling, interfaces, Strategy, Factory, Adapter, money as integers, a payment as a lifecycle, the double click | B1 to B5 |
| Intermediate | Read a Spring service | Template Method, State, Observer, Decorator, Builder, idempotency keys, the order guard, asynchronous confirmation and `waitMs`, routing modes | I1 to I5 |
| Advanced | Reason about threads and failure | Unknown outcomes, reconciliation, failover danger, at-least-once webhooks, locking design, SOLID and GRASP mapped to classes, Dependency Inversion enforced by a test, change cost | A1 to A5 |

The story to keep in mind: a shopper pays order O1 (INR 999.00, that is 99900 minor units) with a simulated card, UPI address or wallet. The
gateway picks a provider, tracks the payment as a small state machine, answers a duplicate request safely, resolves a provider timeout by asking the
provider afterwards, and refunds on the merchant's request. The week asks one question: how do you keep a payment gateway correct when the code
must grow (new providers), the network misbehaves (timeouts, duplicates, lost callbacks) and money is at stake?

All providers, cards, UPI addresses, wallets and orders are fictional and simulated inside the application; the "tokens" such as `tok_card_ok_001` are
fixed test constants, not credentials. State is in memory: a restart forgets payments, keys and event ids and re-creates the fixture (orders O1=99900,
O2=250000, O3=4950, all INR, port 20501 on 127.0.0.1, 17 section 8 item 1).

---

# Tier 1: Beginner

## 1.1 Coupling: the if/else that grows

**In a kid's words.** A toy box where every toy has its own lid, and the box itself knows how to open each lid. Add a new toy and you must rebuild the
box. Now imagine the box only says "open yourself" and each toy knows how.

**The pain.** `LegacyPaymentProcessor.pay` is one long method: `if (method.equals("CARD")) ... else if (method.equals("WALLET")) ... else { /* UPI */ }`.
Inside each branch it calls the vendor client directly (`vendors.cardCo().authorizeAndCapture(request)`), computes the fee inline
(`amount * 200 / 10000`), writes a status string (`"SUCCEEDED"`), and repeats the instrument regular expression. To add a provider you edit this
method and its tests, and every edit can break the other branches. The class is also where the money-losing defects hide (no idempotency, a timeout
treated as failure), because nobody can read a single `pay` method of about 160 lines with confidence.

**Precisely.** Coupling is how much one piece of code must know about another to work. High coupling means a change in one place forces changes in
many. Cohesion is how closely the parts of one unit belong together. The design goal is low coupling between units and high cohesion inside them
(GRASP, section 3.6). The tool `changecost` (lab `Cli`) puts numbers on it by scanning the source text: how many `if (`, `else if`, `switch (`, `case `
and `?` tokens a package has, and how often it names a provider.

**In PayPlay.** Two engines implement one interface, `core.PaymentFacade`: the refactored `core.PaymentService` (default) and the legacy class (lab
only, `payplay.engine=legacy` with `payplay.lab.enabled=true`). Same HTTP contract, very different insides. Scenario S05-06 runs the same requests
against both and compares what reaches the vendor ledger. `bash scripts/tool.sh changecost --root .` prints `core_provider_mentions` (PREDICTED 0: the
core names no provider) next to `legacy_provider_mentions` (PREDICTED above 0) and the line and branch counts (REPORT ONLY, indicative, not a
quality metric: see [09 Scenarios](09-SCENARIOS.md)).

**When NOT to refactor.** When the code is small, stable and will not grow. Three `if` branches that never change are cheaper than four classes. The
refactor in this project is justified by what the legacy class cannot do safely, not by taste.

## 1.2 An interface is a promise; polymorphism is keeping it

**In a kid's words.** A wall socket promises "two holes, 230 volts". Any lamp with the right plug works; the socket never asks which lamp it is.

**The pain.** In the legacy class the gateway knows CardCo's request type, Walletly's result object and UpiNet's status strings. When Walletly renames a
field, the gateway breaks.

**Precisely.** An interface declares what a unit can do; callers depend on it instead of on a concrete class (the Dependency Inversion Principle,
section 3.5). Polymorphism lets many classes answer the same call differently. In Java the call `provider.charge(request)` runs the method of whichever
object `provider` really is.

**In PayPlay.** `port.PaymentProvider` extends three small interfaces: `ChargePort.charge`, `RefundPort.refund`, `StatusPort.queryStatus`, plus `name()` and
`capabilities()`. The orchestration (`PaymentService.charge`) holds a `List<PaymentProvider>` and calls `candidate.charge(request)`; it does not know
whether the object is CardCo's adapter wrapped in two decorators or a test fake. The answer is always a `ProviderResult` with exactly one of five
outcomes: APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN (section 1.7 and 3.2 say why five).

**When NOT to use it.** One implementation with no foreseeable second one and no need to fake it in a test does not need an interface.

## 1.3 Strategy: one job, swappable ways

**In a kid's words.** To get to school you can walk, cycle or take the bus. The goal is the same; the plan differs, and you pick the plan, not a new
child.

**The pain.** Fee arithmetic, instrument checks and routing sat inside the same `if` chain. A rule such as "UPI addresses end in `@payplay`" lived twice
(legacy and refactored), so a change needed two edits.

**Precisely.** Strategy puts a family of interchangeable algorithms behind one interface so the caller picks one at run time. The caller depends on the
interface only. It replaces a type-switch with polymorphism.

**In PayPlay.** Three strategy families, all visible in `GET /lab/patterns` under the group "Strategy":

| Family | Interface | Implementations | What varies |
|---|---|---|---|
| Payment method | `core.method.MethodHandler` | `CardHandler`, `UpiHandler`, `WalletHandler` (shared base `RegexMethodHandler`), looked up by `MethodHandlers.of(method)` | the instrument grammar and the mask (`***001`, `***001@payplay`) |
| Routing | `provider.routing.RoutingStrategy` | `ByMethodRouting`, `FailoverRouting`, `LowestFeeRouting`, switched at run time by `SwitchableRouting` | which provider (or ordered list) gets the payment |
| Fee | `provider.fee.FeePolicy` | `FlatFee(long minor)`, `PercentFee(int basisPoints)` | how a provider's fee is computed from the amount |

`PaymentService.validate` never writes `if (method == CARD)`: it asks `methods.of(method).validate(instrument)`, then `routing.route(...)`, then
`candidates.get(0).capabilities().fee().feeFor(amount)`. Adding a wallet type is one handler class plus one `register` line in `MethodHandlers`.
Proved by `MethodHandlersTest`, `FeePolicyTest`, `RoutingStrategiesTest` (PREDICTED to pass, not executed) and scenario S05-02.

**When NOT to use it.** If the "strategies" differ by one constant, pass the constant. `PercentFee` and `FlatFee` earn their place because the formula
differs; two flat fees of different sizes would be one class with a field (and `FlatFee(0)` for UpiNet is exactly that).

## 1.4 Factory and registry: who builds the object

**In a kid's words.** A bakery counter: you say "one baguette" and the baker decides the flour, oven and time. You never walk into the kitchen.

**The pain.** In the legacy class the vendors are used straight from `VendorSimulators`; the list of providers for `GET /providers` is a fixed literal
(`List.of(new ProviderView("cardco", ...), ...)`), so "add a provider" means editing that list, the `pay` method and the refund method.

**Precisely.** A Factory centralises creation so callers depend on an abstraction rather than a constructor. A registry is the lookup of what was built.
Here the factory itself is closed for modification: it only knows `ProviderBlueprint` recipes, discovered by component scan.

**In PayPlay.** Each provider has a one-class recipe, for example `CardCoBlueprint` (`name()` is `"cardco"`, `create(clock)` returns
`new CardCoAdapter(vendors.cardCo())`). `ProviderFactory.build(enabledNames)` looks each name up in a sorted map of blueprints (unknown name gives
`IllegalArgumentException`), asks the blueprint for the adapter, and wraps it as `MeteredProvider(TimeoutGuardProvider(adapter))`.
`ProviderRegistry` holds the result: `find(name)`, `all()` and `supporting(method)`, ascending by name. `GET /api/v1/providers` prints it, so the
factory is visible from outside. `payplay.providers.enabled=cardco,upinet,walletly` decides who is built; `zenpay` exists as a blueprint but is only
registered when listed (S05-01). A second, tiny factory is `domain.state.PaymentStates.of(status)`. Proved by `ProviderFactoryTest`,
`ProviderRegistryTest`, `ExtensibilityTest` (PREDICTED to pass) and S05-01.

**When NOT to use it.** A factory for one class that is constructed in one place is ceremony. The blueprint-plus-factory pair is the most
over-engineered-looking piece of this project for a three-provider system (defect 13); it pays when providers are added by different people or
configured per environment.

## 1.5 Adapter: a plug converter

**In a kid's words.** You travel from India to the UK with a charger that has round pins. A plug converter does not change the charger or the wall; it
changes the shape in between.

**The pain.** The four vendors were made on purpose with incompatible shapes. CardCo takes a `CardCoRequest` and answers a response with code `00` or
`51`. Walletly takes a `WalletDebit` and returns a result object with `errorCode`. UpiNet answers the string `ACCEPTED` and confirms later. ZenPay
returns result objects of its own. A gateway that speaks all four dialects has four dialects in every method.

**Precisely.** Adapter converts one interface into the one the client expects, without changing either side. The adaptee (the vendor class) stays
untouched; the adapter is the only code that knows both vocabularies.

**In PayPlay.** `provider.CardCoAdapter`, `UpiNetAdapter`, `WalletlyAdapter`, `ZenPayAdapter` each translate to `ProviderResult`. Example from
`CardCoAdapter.translate`: code `00` becomes `approved(authId)`, the issuer timeout code becomes `unknown(provider_timeout)`, `51` becomes
`declined(reason)`. The vendor classes live in `provider.vendor` (`CardCoClient`, `UpiNetGateway`, `WalletlyApi`, `ZenPayClient`), and
`ArchitectureRulesTest` forbids `core` and `api` from importing that package, so the vendor's types physically cannot leak upward. Proved by the
adapter contract tests (section 2.1) and `CardCoClientTest`, `UpiNetGatewayTest`, `WalletlyApiTest`, `ZenPayClientTest` (PREDICTED to pass).

**When NOT to use it.** When you own both sides, change the side. An adapter hides a foreign API you cannot change; here the vendors are
deliberately foreign.

## 1.6 Money is an integer

**In a kid's words.** Count coins, not "about a rupee and a half". A coin is never cut in pieces on the table.

**The pain.** `double` cannot store 0.1 exactly; adding it ten times does not give 1.0. A gateway that sums fees in floating point eventually
disagrees with the bank by a paisa, and a paisa multiplied by a million payments is a reconciliation incident.

**Precisely.** Store money as an integer count of the smallest unit and divide only when printing. Rounding then becomes an explicit, testable
choice. This project uses `long` minor units, INR only (1 INR = 100 minor units), valid amounts 1 to 10000000 (ADR-002, see
[adr/ADR-002-money-as-long-minor-units-inr-only.md](adr/ADR-002-money-as-long-minor-units-inr-only.md)).

**In PayPlay.** Order O1 is `99900` (INR 999.00), O2 `250000`, O3 `4950`. `PercentFee(basisPoints).feeFor(amount)` is
`Math.multiplyExact(amount, basisPoints) / 10_000L`: integer arithmetic, rounded down, and `multiplyExact` throws instead of silently overflowing.
`PercentFee(200)` prints "2.00 percent of the amount" (formatted with `Locale.ROOT`, 17 section 8 item 27). `FlatFee(1000)` prints
"flat 1000 minor units". The amount must equal the order's total (422 `amount_mismatch`); there is no partial payment in this week (item 5).

**When NOT to use it.** Integers are right for amounts. They are awkward for exchange rates and interest: those need a decimal type or a defined
scale, and are out of scope (single currency).

## 1.7 A payment is a lifecycle, and "I do not know" is a valid answer

**In a kid's words.** A parcel moves: packed, on the road, delivered, or lost. "On the road, nobody has called yet" is a real place on the map, not
a mistake.

**The pain.** The legacy class keeps the status as a `String` that is overwritten (`p.status = "FAILED"`). Nothing stops `FAILED` from becoming
`SUCCEEDED`, a refund of a payment that never succeeded is attempted, and a provider timeout collapses into `FAILED`, so the customer pays again.

**Precisely.** Model the lifecycle as explicit states with allowed transitions (State, section 2.2). The important design move is to add a state for
the honest answer when the outcome is not known (UNKNOWN), and to give every provider answer one of five outcomes so the caller can decide what is
safe next:

| `ProviderResult.Outcome` | Meaning | What the gateway may do next |
|---|---|---|
| APPROVED | Money moved | SUCCEEDED |
| DECLINED | A definitive no (for example `insufficient_funds`) | DECLINED, never retry or fail over |
| ACCEPTED_PENDING | Accepted, the result will arrive by webhook (UpiNet) | stay PENDING, wait for the webhook or reconcile |
| NOT_PROCESSED | The provider certainly did nothing | FAILED, or try the next provider (failover) |
| UNKNOWN | Ambiguous, typically a timeout | UNKNOWN, never fail over, reconcile later |

**In PayPlay.** Eight statuses: CREATED, PENDING, SUCCEEDED, DECLINED, FAILED, UNKNOWN, PARTIALLY_REFUNDED, REFUNDED. `PaymentStatus.terminal()` is
true for DECLINED, FAILED, REFUNDED; `settled()` is true for everything except CREATED, PENDING and UNKNOWN (the outcome of the charge is known).
`PaymentService.applyOutcome` is a six-line mapping from the five outcomes to triggers. The central safety property is stated twice in the code:
`UnknownState` ("never retried or failed over blindly") and `charge` ("UNKNOWN never fails over because a second provider could charge twice").

**When NOT to use it.** A flag such as `paid=true/false` is enough only where there is truly no "maybe". Whenever a remote call can time out
after doing its work, a two-valued flag lies.

## 1.8 The double click

**In a kid's words.** You press the lift button twice because nothing lit up. The lift must not come twice and charge you for two rides.

**The pain.** Browsers retry, mobile networks drop the response after the server acted, impatient users double-click, and clients automatically
retry after a timeout. Every one of them sends the same request again. With the legacy engine each request gets a fresh merchant reference
`LEG-<n>`, so each one charges (S05-06 predicts 20 charges for 20 identical requests; the assertion only demands at least 2).

**Precisely.** An operation is idempotent when repeating it has the same effect as doing it once. A payment POST is not idempotent by nature, so the
client sends an `Idempotency-Key` header and the server remembers the key: the first request does the work, later ones get the stored answer. Section
2.6 explains the mechanism.

**In PayPlay.** Header `Idempotency-Key`, regex `^[A-Za-z0-9._-]{8,64}$`. Three answers for `POST /api/v1/payments`: `201` created and final
(SUCCEEDED, DECLINED, FAILED), `202` created and not final (PENDING, UNKNOWN), `200` with `Idempotent-Replay: true` for a repeat of an earlier
request. A DECLINED payment is still `201`: the resource exists and the business outcome is in `status`.

**When NOT to use it.** Safe reads (`GET`) are idempotent already; keys on them are noise.

## 1.9 Reading the response of a payment

The view returned by `PaymentView` has these properties in this order: `paymentId`, `orderId`, `amount`, `currency`, `method`, `instrumentMask`,
`provider`, `fee`, `status`, `refundedAmount`, `failureCode`, `createdAt`, `updatedAt`. Ids: payment `PAY-000001`, refund `RFD-000001`, receipt
`RCT-000001`. Timestamps are UTC ISO-8601 with `Z` and seconds. Every error has the body `{"status":409,"error":"order_already_paid","message":"..."}`:
clients write code against `error`, never against `message`. Instruments are never echoed, only masked.

---

## Tier 1 worked examples (ILLUSTRATIVE, hand-computed from the code)

### B1. Fees of order O1 by hand

`PercentFee(200).feeFor(99900)` is `99900 * 200 / 10000`. `99900 * 200 = 19,980,000`; divided by 10,000 gives exactly `1998`. So CardCo charges INR
19.98 on INR 999.00. Walletly (`PercentFee(100)`): `99900 * 100 / 10000 = 999`. ZenPay (`FlatFee(1000)`): `1000`. UpiNet (`FlatFee(0)`): `0`. These are the
numbers S05-02 asserts for CARD (1998), UPI (0), WALLET (999).

Rounding down: for an amount of 4999 minor units, `4999 * 200 = 999,800`, divided by 10,000 is 99.98, and integer division gives `99`. Order O3 is 4950,
so `4950 * 200 / 10000 = 99.0`, exactly `99`. The fee is information on the payment (`PaymentView.fee`), computed from the first routing candidate; it
is not charged on top of the amount in this simulation.

### B2. Masking an instrument

`CardHandler` and `WalletHandler` keep `"***"` plus the last three characters. `tok_card_ok_001` becomes `***001`; `wal_low_007` becomes `***007`.
`UpiHandler` keeps the three digits and the handle: `ok001@payplay` becomes `***001@payplay`. Check the rule with the grammar: UPI is
`^(ok|slow|fail|never)([0-9]{3})@payplay$`, and the mask uses capture group 2. A 16-digit PAN-like string fails every grammar and is rejected with 400
`invalid_instrument`; it appears in no response (S05-12 asserts this against the body, the logs are checked for the secrets only).

### B3. Match the pain to the pattern

| Pain in the baseline | Pattern or principle | PayPlay class |
|---|---|---|
| Every new method adds a branch in `pay` | Strategy | `MethodHandler`, `MethodHandlers` |
| Every new provider edits `pay` and `providers()` | Factory plus Adapter | `ProviderFactory`, `ProviderBlueprint`, `*Adapter` |
| A rule exists in two places | One owner for a rule (Information Expert) | `RequestValidation`, `Payment.addRefund` |
| Status is an overwritable string | State | `Payment`, `PaymentStates`, eight state classes |
| A timeout becomes FAILED, retry charges twice | Explicit UNKNOWN plus reconciliation | `UnknownState`, `Reconciler` |
| Duplicates charge again | Idempotency (Pure Fabrication) | `IdempotencyRegistry` |
| Receipts, audit, counters tangled in `pay` | Observer | `PaymentEventBus`, `ReceiptListener` |
| Timeout and metrics code repeated per vendor | Decorator | `TimeoutGuardProvider`, `MeteredProvider` |

### B4. Which HTTP status for which payment (S05-02, S05-07 shapes)

CARD `tok_card_ok_001` on O1: the provider answers APPROVED inside the call, the payment is SUCCEEDED, the answer is `201`. CARD `tok_card_decline_001`:
DECLINED with `failureCode` `insufficient_funds`, still `201`. UPI `slow001@payplay` without `waitMs`: UpiNet answers ACCEPTED_PENDING, the payment stays
PENDING, the answer is `202`; the confirmation arrives about 1500 ms later by webhook. The same request again with the same key: `200` and
`Idempotent-Replay: true`, showing the current state. Mnemonic: 201 means "the work is over", 202 means "the work is in progress", 200 means "I have seen
this before".

### B5. The order of the checks (why the answer is not always the first mistake you made)

A request with the right key but several mistakes is answered by the first failing check in this order: web layer (size, media type, JSON shape), key
(400 `invalid_idempotency_key`), `waitMs` (400 `invalid_wait`), order exists (404 `unknown_order`), currency (400 `invalid_currency`), amount range
(400 `invalid_request`), amount equals the order total (422 `amount_mismatch`), method (400 `unsupported_method`), instrument (400 `invalid_instrument`),
provider hint registered (400 `unsupported_provider`) and capable (422 `provider_not_capable`), at least one routing candidate (422
`no_provider_for_method`). Try on paper: order O1, amount 0, method BITCOIN gives 400 `invalid_request` (the range check comes before the method
check). Order O1, amount 99901, method CARD, instrument `tok_card_ok_001` gives 422 `amount_mismatch`. Order O9 with anything gives 404 `unknown_order`
before the amount is even looked at. All of these happen before the idempotency claim, so they have no side effect and never store a key.

---

# Tier 2: Intermediate

## 2.1 Template Method: a fixed recipe with blanks

**In a kid's words.** A recipe card for pancakes says: mix, pour, flip, serve. The steps and their order are printed; only the topping line is
left blank for each child to fill in.

**The pain.** Four adapters written independently would translate failures four ways. One would turn a connection error into DECLINED, another into
UNKNOWN, a third would let the exception escape. The core would then need four special cases, which defeats the Adapter.

**Precisely.** Template Method fixes the skeleton of an algorithm in a base-class method (usually `final`) and lets subclasses override named steps.
The base class controls the order and the error policy, the subclass supplies the vendor-specific parts. It also guards the Liskov Substitution
Principle: every subclass behaves the same way towards the caller.

**In PayPlay.** `provider.AbstractProviderAdapter<Q, R>` has `final charge(...)`: `validate -> toVendorRequest -> callVendor -> translate ->
afterTranslate`, all inside one `try`. `refund` and `queryStatus` call one hook each. Any `RuntimeException` goes through one private `failure(e,
readOnly)`:

| Exception | During charge or refund | During queryStatus |
|---|---|---|
| The vendor's own "cannot connect" exception (`isConnectionFailure` is true) | NOT_PROCESSED `provider_down` (nothing was done, safe to fail over) | UNKNOWN `provider_down` (a read that failed proves nothing) |
| Anything else | UNKNOWN `provider_error` | UNKNOWN `provider_error` |

The distinction is the heart of the week: a vendor that refuses the connection did nothing, so NOT_PROCESSED is a fact; a status query that failed
says nothing about whether a charge exists. Each adapter implements only `toVendorRequest`, `callVendor`, `translate`, `executeRefund`,
`executeQuery` and `isConnectionFailure`. A miniature of the same idea is `core.method.RegexMethodHandler` (fixed `validate`, the mask is the hook).
Proved by `ProviderContractTest` and its four subclasses `CardCoAdapterContractTest`, `UpiNetAdapterContractTest`, `WalletlyAdapterContractTest`,
`ZenPayAdapterContractTest`: 14 shared contract tests run once per adapter. `UpiNetAdapterContractTest` skips 2 inherited tests with `assumeTrue`
(the `timeout` and `late` keywords do not exist for UPI), so `test.sh` is PREDICTED to report skipped=2 (17 section 8 item 21).

**When NOT to use it.** Inheritance couples subclass to base. If two adapters shared nothing but the idea, composition (a helper object) is lighter.
Here the shared skeleton includes the error policy, which is exactly what you want to forbid subclasses from changing.

## 2.2 State: the object behaves according to where it is

**In a kid's words.** A traffic light: green, amber, red. At red the rule "cars go" is simply not available. You do not ask a long list of questions;
you look at which light you are in.

**The pain.** With a `String status`, every method that touches it begins with `if (status.equals("SUCCEEDED") || ...)`. Rules about which moves are
legal end up scattered or missing, so the legacy engine can refund anything and "un-fail" a payment.

**Precisely.** State represents each stage as an object (or class) with its own rules, and the owner delegates behaviour to the current state object.
The transition table is the contract; the pattern turns it into code that cannot be skipped.

**In PayPlay.** `domain.state.PaymentState` has `status()`, `accepts(trigger)` and `next(trigger)`. Eight final classes (`CreatedState`,
`PendingState`, `UnknownState`, `SucceededState`, `PartiallyRefundedState`, `DeclinedState`, `FailedState`, `RefundedState`) extend
`AbstractPaymentState`, which derives `accepts` and the `IllegalTransitionException` once from one method per state, `targetOf(trigger)`. States are
singletons, handed out by `PaymentStates.of(status)`. `Payment.apply(trigger, now, detail)` is `synchronized`: it asks `state.next(t)` (throws before
any mutation), swaps the state, appends a `PaymentEvent` with the next `seq` from 1 and calls `notifyAll()` for `awaitSettled`. The table:

| From | Accepts (to) | Count |
|---|---|---|
| CREATED | SENT (PENDING), PROVIDER_FAILURE (FAILED) | 2 |
| PENDING | PROVIDER_SUCCESS, RECONCILED_SUCCESS (SUCCEEDED); PROVIDER_DECLINE, RECONCILED_DECLINE (DECLINED); PROVIDER_FAILURE, RECONCILED_FAILURE (FAILED); PROVIDER_TIMEOUT (UNKNOWN) | 7 |
| UNKNOWN | the same six as PENDING, but not PROVIDER_TIMEOUT | 6 |
| SUCCEEDED | REFUND_PARTIAL (PARTIALLY_REFUNDED), REFUND_FULL (REFUNDED) | 2 |
| PARTIALLY_REFUNDED | REFUND_PARTIAL (PARTIALLY_REFUNDED), REFUND_FULL (REFUNDED) | 2 |
| DECLINED, FAILED, REFUNDED | nothing (terminal) | 0 |

2 + 7 + 6 + 2 + 2 = 19 accepted cells of 8 states times 10 triggers = 80. `PaymentStateTableTest` checks all 80 cells and the count of 19 (PREDICTED to
pass, not executed). A rejected transition is `IllegalTransitionException` (HTTP 409 `illegal_transition`); on the webhook path it is caught and
answered `ignored` (section 3.3). `Payment.addRefund` applies `REFUND_FULL` when the total reaches the amount, otherwise `REFUND_PARTIAL`, under the
same monitor as the amount check, so two concurrent refunds cannot exceed the captured amount together.

**When NOT to use it.** With three states and no per-state behaviour, an enum and a map of allowed moves is enough. State classes pay when behaviour
differs per state and the table is large enough to be wrong by hand. Note what is honest here: the eight classes only hold a `switch` each, not rich
behaviour; the benefit is the single exhaustively tested table, not polymorphic richness (known defect 13).

## 2.3 Observer: shout it once, whoever cares will listen

**In a kid's words.** The class bell rings once. The teacher, the cleaner and the kids each react in their own way; the bell does not know them.

**The pain.** In a coupled gateway, "send a receipt, write the audit log, count the metric" sits inside `pay`. A bug in the receipt code fails the
payment, and a new reaction (an alert) means editing the payment code.

**Precisely.** Observer lets a subject publish events to subscribers it does not know. Failure isolation matters: a subscriber must not be able to
break the publisher.

**In PayPlay.** `observer.PaymentEventBus` (`subscribe`, `publish`) delivers synchronously, in subscription order, on the publisher's thread, to
`PaymentListener`s. A listener that throws is caught, counted in `listenerFailures()` and skipped; the others still get the event. The per-type counter
is incremented after all listeners ran (the "total last" rule), so a reader that sees a count also sees the failures that event caused. Event types:
`payment.created`, `payment.state_changed` (detail `FROM->TO via TRIGGER`), `payment.failover`, `refund.completed`, `webhook.applied`,
`webhook.duplicate`, `webhook.ignored`, `reconcile.resolved`. Listeners:

| Listener | Job | Guard against double work |
|---|---|---|
| `AuditTrailListener` | keeps the trail per payment | none needed |
| `ReceiptListener` | issues `RCT-000001` for `PAY-000001` on the first state change to SUCCEEDED | `putIfAbsent`, so a webhook, a reconciliation or a duplicate event never issues a second receipt |
| `CounterListener` | counts events by type | none needed |
| `FaultyListener` | throws on every event while enabled (lab only, S05-10) | demonstrates the isolation |

`core.Transitions` is the publisher side: it reads the from and to status under the payment's monitor, releases it, then announces, because a listener
may be slow. Proved by `PaymentEventBusTest`, `ListenersTest`, `PaymentDomainEventTest`, `ObserverAndResetTest` (PREDICTED to pass) and S05-10.

**When NOT to use it.** The bus is synchronous: isolation covers exceptions, not slowness, so a slow listener slows the payment request (known defect
11). A listener that must never delay a payment belongs behind a queue, which is deliberately not built here. Do not use events for flow that must
happen: the receipt is a reaction, not a step of the payment.

## 2.4 Decorator: wrap it without changing it

**In a kid's words.** A gift is wrapped in paper, then a ribbon. The gift inside is unchanged, and you can unwrap one layer without touching the other.

**The pain.** Timeout code and metric counting copied into each adapter would be written four times and drift apart; a fifth provider would forget
the timeout.

**Precisely.** A Decorator implements the same interface as the object it wraps and adds behaviour before or after delegating. Because the interface is
the same, decorators stack in any order and the caller cannot tell.

**In PayPlay.** `ProviderFactory` builds every provider as `MeteredProvider(TimeoutGuardProvider(adapter))`.
`TimeoutGuardProvider` submits each call (`charge`, `refund` and `queryStatus` alike) to a virtual-thread executor and waits `payplay.provider.timeout-ms`
(default 800, range 1..10000). On timeout it calls `future.cancel(true)`, which interrupts the vendor's own sleep, and returns UNKNOWN
`provider_timeout`. A vendor "down" exception never reaches the guard because the adapter already translated it; a bug (an unexpected runtime exception)
is rethrown unchanged. `MeteredProvider` counts calls and outcomes in `ProviderMetrics`; an exception is counted as UNKNOWN and rethrown. Because the
metered layer is outermost it sees the guard's verdict: a timed-out call is counted `unknown`. Proved by `TimeoutGuardProviderTest`,
`MeteredProviderTest`, `ProviderMetricsTest` (PREDICTED to pass; guard timeouts in provider tests are 600 to 1000 ms) and S05-05.

**When NOT to use it.** Do not decorate what could be a line in the one place that calls it. Here there are four providers and three operations each, so
the repetition is real. A known limit: the guard uses a virtual-thread-per-task executor with no bulkhead, so a slow provider can accumulate cancelled
but not limited vendor calls (defect 8).

## 2.5 Builder: assemble it, check it, then freeze it

**In a kid's words.** Ordering a sandwich on a form: bread, filling, sauce. The kitchen only starts when the form is complete and sensible, and once
started nobody changes the sandwich.

**The pain.** A constructor with five loosely typed parameters, `new ProviderCharge("PAY-1", 99900, "INR", CARD, "tok...")`, is easy to call with
two strings swapped. An object that can exist half-built passes invalid data deep into the system.

**Precisely.** A Builder collects fields with named methods and validates in `build()`, so an invalid object cannot exist. The product is immutable
(a Java record here), which makes it safe to share between threads.

**In PayPlay.** `port.ProviderCharge.builder()` is on the live path: `PaymentService.charge` builds the charge from the payment (`merchantRef` is the
payment id) and `build()` rejects a blank merchant reference, an amount below 1 and missing fields with `IllegalArgumentException`; its `toString`
prints `instrument=***`, so a log line cannot carry the instrument. `domain.PaymentRequest.builder()` validates non-null fields and the amount range
(400 `invalid_request`, messages name the field, never the value). Be honest about what the code does: reading the sources, `PaymentRequest.builder()` has
no caller on the pay path (the web layer passes a `PayCommand` and `RequestValidation` does the checks); it is exercised by `PaymentRequestTest`
(8 tests) and listed in `GET /lab/patterns`. Treat it as a teaching artefact, not as proof that the service uses it (verify with a text search on the
Mac; this guide did not run one). Proved by `ProviderChargeTest`, `PaymentRequestTest` (PREDICTED to pass).

**When NOT to use it.** Records with three fields, or an object created in one place, do not need a builder. Two builders for two views of one request is
duplication; the second one here is the over-engineering the project itself flags (defect 13).

## 2.6 Idempotency: the cloakroom ticket

**In a kid's words.** You hand in your coat and get ticket 17. If you come back and say "ticket 17" twice, you still get one coat, and if you say
ticket 17 but describe a different coat, the attendant refuses.

**The pain.** Without it, a retried POST creates a second payment and a second charge. Even the vendor cannot always help: Walletly is deliberately NOT
idempotent (`debit` twice with the same merchant reference debits twice), so the gateway's own idempotency is the only protection (S05-03 asserts
vendor `charges` 1).

**Precisely.** The client chooses a unique key per intended operation. The server stores `(scope, key)` with a fingerprint of the request body and the
result. A repeat with the same key and fingerprint gets the stored result; the same key with a different body is a client bug and is refused; a repeat
that arrives while the first is still running waits for it. Errors must not be stored, or a transient failure would be replayed for ever.

**In PayPlay.** `idempotency.IdempotencyRegistry.claim(scope, key, fingerprint)` is atomic (`ConcurrentHashMap.putIfAbsent`): exactly one caller gets
`fresh()`, the others carry `fingerprintMatches()` and the same `CompletableFuture`. The scope is `"pay"` or `"refund"`. The fingerprint is the SHA-256 hex
of `orderId|amount|currency|method|instrument|providerHint` (a null hint counts as empty). Flow in `PaymentService.pay`:

1. validate with no side effects (so bad requests never claim a key);
2. `claim`: a duplicate with a different fingerprint is 422 `idempotency_key_reused`; with the same fingerprint it waits at most
   `payplay.idempotency.wait-ms` (default 3000, range 100..30000) for the payment id and answers `200` replay (503 `request_in_progress` on timeout);
3. the fresh caller creates the payment under the order guard and charges;
4. `complete(scope, key, paymentId)` publishes the id to every waiting duplicate;
5. in a `finally`, if the claim was never completed, `abandon` removes the entry (the same key may be retried) and releases waiters with 409
   `idempotency_abandoned`.

A replay answers with the CURRENT state of the payment, not a frozen copy: a replay of a PENDING UPI payment a second later can already say SUCCEEDED.
`IdempotencyRegistryTest` (13 tests) and `IdempotencyTest` (8, including 32 concurrent identical requests charging once) are PREDICTED to pass; S05-03
runs 20 concurrent requests through the lab `duplicates` command.

**When NOT to use it.** Keys on natural-idempotent operations. Also be honest about the limits: the registry has no expiry and no size bound (defect
7) and is local to one process (defect 1): two instances behind a load balancer would each accept the same key. A real gateway stores keys in shared,
durable storage with a retention window.

## 2.7 The order guard: a second defence for a different mistake

**In a kid's words.** The idempotency ticket stops you from collecting the same coat twice. The order guard is the rule "this seat is taken", which
also stops two different people from sitting on the same seat even though each has their own ticket.

**The pain.** Two browser tabs, or a mobile app and a web page, send two payments for order O1 with two different keys. Idempotency cannot know they
belong together.

**Precisely.** Enforce the business invariant on the business key, here the order, in one critical section, and keep the critical section short
(never call a remote system inside it).

**In PayPlay.** `PaymentService.createUnderOrderGuard` holds a per-order lock (`store.orderLock(orderId)`) while `guardOrder` inspects the other
payments of the order and the new `Payment` is created: another payment SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED gives 409 `order_already_paid`;
another CREATED, PENDING or UNKNOWN gives 409 `payment_in_progress`; DECLINED or FAILED earlier payments do not block a new attempt. The provider call
happens AFTER the lock is released, so the lock is held for microseconds, not for a provider timeout. A guard failure abandons the claim, so the
client may retry the same key later. Proved by `OrderGuardTest` (6 tests, PREDICTED to pass) and S05-03 (20 concurrent requests with different keys:
one SUCCEEDED, the others 409, vendor charges 1).

**When NOT to use it.** If a business really allows several payments per order (split tender), the guard is wrong and the invariant must be about
the paid total instead. Also remember UNKNOWN blocks the order on purpose, which is safe but means a stuck UNKNOWN blocks the customer until
reconciliation resolves it (section 3.1).

## 2.8 Asynchronous providers, webhooks and the bounded wait

**In a kid's words.** You order food and get a buzzer. The kitchen buzzes when ready. You can stand at the counter and wait (but not for ever), or sit
down and be called.

**The pain.** UpiNet is asynchronous: `collect` answers `ACCEPTED` at once and the result arrives later as a callback. The legacy engine hides this by
blocking the request thread, polling the vendor every 50 ms for at most 2500 ms; then the payment stays PENDING for ever because there is no webhook
support. A thread held while nothing happens is a scarce resource wasted.

**Precisely.** For an asynchronous provider the correct internal model is PENDING plus a callback. A synchronous client API can be offered on top by
waiting, but the wait must be bounded and its cost known: each waiting request holds a server thread.

**In PayPlay.** `UpiNetAdapter` turns `ACCEPTED` into `ProviderResult.pending(...)`; the payment stays PENDING. `UpiNetGateway` schedules the
confirmation on its single scheduler thread after 200 ms (`ok`, `fail`) or 1500 ms (`slow`) and calls `WebhookEmitter.emit`. The implementation,
`config.InProcessWebhookEmitter`, signs the body (HMAC-SHA256, section 3.3) and calls `PaymentFacade.webhook`, exactly as an HTTP callback would arrive.
The emitter resolves the facade lazily (`ObjectProvider`) to avoid a bean cycle. `waitMs` (query parameter, 0..5000, else 400 `invalid_wait`) makes
`PaymentService.awaitConfirmation` call `Payment.awaitSettled(waitMs)`, a guarded `wait`/`notify` loop on the payment's monitor: the request returns as
soon as the status is settled or the time is over. After a timed-out wait the answer is still `202 PENDING`; the payment is not failed. The keyword
`never001@payplay` records the success but never emits (a lost callback): only reconciliation resolves it (S05-07). Proved by `AsyncConfirmationTest`
(6 tests, PREDICTED to pass) and `UpiNetGatewayTest`.

**When NOT to use it.** Do not turn asynchronous work into a long synchronous wait under load: the thread arithmetic (example I4) shows how a few
seconds of waiting multiplies into held threads. Prefer returning `202` and letting the client poll or subscribe, as `waitMs=0` does.

## 2.9 Routing: the same payment, three ways to choose a provider

**In a kid's words.** To buy bread you can always go to the nearest shop (BY_METHOD), try the next shop if the first has no bread (FAILOVER), or go to
the cheapest one (LOWEST_FEE).

**Precisely.** Routing is a Strategy that returns an ordered list of candidates; the orchestration walks the list. A provider hint always routes to that
provider alone, in every mode.

**In PayPlay.** `SwitchableRouting` holds the three strategies and a `volatile` mode, read once per decision, so a runtime switch
(`POST /lab/config?routing=FAILOVER`) never produces a mixture of two strategies. `BY_METHOD` returns the first capable provider ascending by name;
`FAILOVER` returns every capable provider ascending by name; `LOWEST_FEE` returns the capable provider with the lowest `feeFor(amount)` (a strictly
lower fee replaces the choice, so ties go to the first name). `RoutingSupport.hinted` is the one place the hint rule lives. Proved by
`RoutingStrategiesTest` (14 provider-routing tests in the counted group, PREDICTED to pass) and S05-02, S05-04.

**When NOT to use it.** Do not add a routing mode with no business rule behind it. FAILOVER is only safe under the rule of section 3.2.

---

## Tier 2 worked examples (ILLUSTRATIVE, hand-computed)

### I1. Three identical requests at once (idempotency timeline)

Three clients send the same body with key `shop-O1-attempt-1` within a millisecond. Fingerprint F is the SHA-256 of `O1|99900|INR|CARD|tok_card_ok_001|`.

| Step | Request A | Request B | Request C | Registry |
|---|---|---|---|---|
| 1 | `claim("pay", key, F)` returns fresh | `claim` returns not fresh, fingerprint matches | same as B | one entry, future pending |
| 2 | order guard passes, `PAY-000001` created, `payment.created` published | `awaitResourceId(3000)` blocks | blocks | future pending |
| 3 | charges cardco (APPROVED), SUCCEEDED | blocks | blocks | future pending |
| 4 | `complete(..., "PAY-000001")` | wakes with `PAY-000001` | wakes | future done |
| 5 | answers `201` | answers `200` + `Idempotent-Replay: true` | answers `200` + header | entry stays |

Vendor ledger: one charge. If step 3 had thrown a bug, `abandon` would remove the entry and B, C would get 409 `idempotency_abandoned`, and a retry with
the same key would be a fresh claim.

### I2. Same key, different body

Request 1: key K, instrument `tok_card_ok_001`. Request 2: key K, instrument `tok_card_decline_001`. The fingerprints differ (only the instrument part
changed), so `claim` returns not fresh with `fingerprintMatches() == false` and `pay` throws 422 `idempotency_key_reused`; nothing is charged. The point:
a key identifies one intention, and a client that reuses it for another intention has a bug the server must surface instead of silently replaying the
wrong payment. Note what is NOT in the fingerprint: `waitMs` and the headers; changing `waitMs` on a retry is allowed.

### I3. The order guard decision table

| Other payments of O1 | New request answer | Why |
|---|---|---|
| none | proceeds | nothing blocks |
| one DECLINED | proceeds | a declined payment does not block a new attempt |
| one FAILED | proceeds | nothing moved |
| one PENDING | 409 `payment_in_progress` | the first may still succeed |
| one UNKNOWN | 409 `payment_in_progress` | money may have moved |
| one SUCCEEDED | 409 `order_already_paid` | already paid |
| one REFUNDED | 409 `order_already_paid` | the order was paid and refunded; a re-purchase is a new order in this model |

### I4. What `waitMs` costs (Little's law, ASSUMPTION inputs)

`slow001@payplay` confirms 1500 ms after the collect. With `waitMs=0`: answer `202 PENDING` after a few milliseconds, status SUCCEEDED about 1500 ms
later (PREDICTED; S05-07 measures the wall clock and asserts at least 1000 ms between the pay call and the end of `timeline`). With `waitMs=300`:
`202 PENDING` after about 300 ms, payment SUCCEEDED later. With `waitMs=3000`: `201 SUCCEEDED` after about 1500 ms. Held threads by Little's law
`L = lambda x W`: ASSUMPTION lambda = 20 slow UPI payments per second with `waitMs=3000` gives `L = 20 x 1.5 = 30` request threads parked for nothing; with
`waitMs=0` the same load parks about `20 x 0.005 = 0.1` threads. The default Tomcat pool is 200 threads (UNVERIFIED for Boot 4, verify on the Mac), so
30 is 15 percent of it; at 200 payments per second it would be 300 and the pool is exhausted. The wait is bounded by 5000 ms, but a bound is not a cure.

### I5. Which provider gets a CARD payment (zenpay enabled)

| Order amount | `BY_METHOD` | `LOWEST_FEE` (cardco fee, zenpay fee) | `FAILOVER` candidates | hint `zenpay` |
|---|---|---|---|---|
| O1 99900 | cardco | zenpay (1998 vs 1000) | cardco, then zenpay | zenpay alone |
| O2 250000 | cardco | zenpay (5000 vs 1000) | cardco, then zenpay | zenpay alone |
| O3 4950 | cardco | cardco (99 vs 1000) | cardco, then zenpay | zenpay alone |

The break-even amount is where `amount * 200 / 10000 = 1000`, that is 50000 minor units; below it cardco is cheaper, above it zenpay, and a tie at exactly
50000 goes to cardco by name. With zenpay NOT enabled (the default), every row is cardco. `PaymentView.fee` records the first candidate's fee at
creation and is not updated after a failover (documented simplification).

---

# Tier 3: Advanced

## 3.1 Unknown outcomes and reconciliation

**In a kid's words.** You post a letter with a parcel inside and the post office never sends back the "delivered" slip. You do not know whether the
parcel arrived. You do not mail a second parcel at once (it may arrive twice); you phone the post office with the tracking number and ask.

**The pain.** A timeout is not a failure; it is the absence of an answer. The legacy engine maps it to `FAILED`, so the customer retries and the
vendor, which had recorded the first charge (`tok_card_late_001`: records at once, answers after 1500 ms), charges again. S05-06 predicts vendor
`charges` 2 with `uniqueMerchantRefs` 2 for one order (`LEG-1`, `LEG-2`).

**Precisely.** Distributed calls have three results: success, failure and unknown. An unknown result needs a first-class state, a rule that blocks
dangerous follow-ups, and a way to learn the truth afterwards: ask the other party using the same business identifier (here the payment id is the
merchant reference), and compare ledgers.

**In PayPlay.** The guard turns the timeout into UNKNOWN `provider_timeout`; `PaymentService.applyOutcome` applies `PROVIDER_TIMEOUT` and the payment
becomes UNKNOWN (answer `202`). What the system does then:

| Event | Answer | Reason |
|---|---|---|
| Same key again | `200`, `Idempotent-Replay: true`, still UNKNOWN | idempotent replay of the current state |
| New key, same order | 409 `payment_in_progress` | the order guard treats UNKNOWN as "may have moved money" |
| Webhook from the provider decides it | state moves to SUCCEEDED, DECLINED or FAILED | UNKNOWN accepts the provider triggers |
| `POST /api/v1/admin/reconcile` | see below | active resolution |

`Reconciler.run` examines every payment that is PENDING or UNKNOWN and at least `payplay.reconcile.min-age-ms` old (default 0), calls
`provider.queryStatus(paymentId)` and maps the answer: APPROVED gives `RECONCILED_SUCCESS`; DECLINED gives `RECONCILED_DECLINE`; NOT_PROCESSED (the vendor
has no record) gives `RECONCILED_FAILURE` with `failureCode` `not_found_at_provider`; ACCEPTED_PENDING or UNKNOWN leaves it unchanged and counts it in
`stillUnknown`. Then `ledgerMismatches` lists one line per payment where the gateway and the vendor disagree on whether money moved, for example
`paymentId=PAY-000001 gateway=FAILED vendor=APPROVED`; empty means the ledgers agree. The endpoint needs `X-Admin-Token` (401 `unauthorized` without
it, 503 `admin_disabled` while no token is configured). S05-05 predicts both outcomes: the late card is UNKNOWN, vendor `charges` 1, reconciled to
SUCCEEDED; the `timeout` card (the vendor never records) is UNKNOWN and reconciled to FAILED `not_found_at_provider` with vendor `charges` 0.
`ReconciliationTest` (11 tests), `AdminApiTest` (6) are PREDICTED to pass.

**Honest limits.** "No record now" proves nothing about later. A real vendor may still be processing a delayed request, which is what `min-age-ms`
and, in production, a settlement-file comparison and a provider-defined processing window are for. Reconciliation here runs only when called, with no
schedule, backoff or alert (defect 4). `ledgerMismatches` reports a SUCCEEDED payment as a mismatch whenever the vendor answers anything but APPROVED,
including UNKNOWN when the vendor is DOWN or SLOW, so a degraded vendor can produce a false line (defect 16). A refund that times out is reported as
502 `provider_unavailable` and not recorded, so a refund that did happen at the vendor is invisible until retried; the vendor dedupes by `refundRef`
(defect 9).

**When NOT to use it.** If a provider's API is synchronous AND transactional (you can roll back), an unknown state is unnecessary. Card and wallet APIs
are not.

## 3.2 Failover: only when nothing was processed

**In a kid's words.** If the first shop's door is locked, walk to the next shop. If you handed over your money and the shopkeeper went quiet, do NOT go
and pay at the second shop: you may have paid twice for one loaf.

**The pain.** FAILOVER looks like pure resilience and is the classic double-charge generator. After a timeout the first provider may have charged;
trying the second charges again with a different ledger that knows nothing about the first.

**Precisely.** A retry is safe only after a definitive "I did nothing". Everything ambiguous must stop the chain.

| Outcome of the current candidate | Next step in `PaymentService.charge` |
|---|---|
| NOT_PROCESSED and another candidate exists | publish `payment.failover` (detail `cardco->zenpay after provider_down`), try the next |
| NOT_PROCESSED on the last candidate | `PROVIDER_FAILURE` with `failureCode` from the result (`provider_down`) |
| UNKNOWN | `PROVIDER_TIMEOUT`, state UNKNOWN, STOP, no failover |
| DECLINED | `PROVIDER_DECLINE`, STOP (a decline is a business answer, another provider cannot be asked to overrule it) |
| ACCEPTED_PENDING | stay PENDING, STOP |
| APPROVED | `PROVIDER_SUCCESS`, STOP |

Two mechanisms make NOT_PROCESSED trustworthy. A vendor in `VendorMode DOWN` refuses every call by throwing its own connection exception before anything
is recorded, and `AbstractProviderAdapter` translates exactly that exception to NOT_PROCESSED. The guard's executor-closed answer is also
NOT_PROCESSED (`provider_closed`, shutdown only, defect 17). The state machine sees `SENT` applied only once even after a failover
(`FailoverTest.sentIsAppliedOnlyOnceEvenAfterAFailover`), and `Payment.provider()` reports the provider that finally handled it. Proved by `FailoverTest`
(7 tests, PREDICTED to pass) and S05-04, whose case `tok_card_late_001` with `FAILOVER` ends UNKNOWN with the second provider's vendor ledger at
`charges` 0.

Also note what is deliberately not built: a blind retry of the same provider and a circuit breaker. They arrive in a later week; ADR-013 explains why a
blind retry of a charge is dangerous ([adr/ADR-013-failover-only-on-not-processed.md](adr/ADR-013-failover-only-on-not-processed.md)). Retrying is safe only
when the callee is idempotent by the same reference: CardCo and ZenPay are, Walletly is not.

**When NOT to use FAILOVER mode.** When the second provider supports a different method set or fee agreement the business has not approved; and never
as a substitute for deciding what UNKNOWN means.

## 3.3 Webhooks: at-least-once delivery, signed

**In a kid's words.** A courier rings your bell to say "your parcel is here". If you are slow to answer he rings again, and sometimes a call from last week
is repeated by mistake. You need a way to know it is really the courier (a secret handshake) and a list of the calls you already handled.

**The pain.** Providers retry callbacks until they get a 2xx, so every event can arrive twice, late or out of order, and anybody can post to a public
URL. Applying every callback blindly lets a duplicate or forged message change money state.

**Precisely.** Authenticate first, validate strictly, make the handler idempotent by event id, apply only what the state machine accepts, and answer 2xx
for authentic messages that are not applicable (so the provider stops retrying) while recording why.

**In PayPlay.** `WebhookSigner` computes HMAC-SHA256 of the raw body with the shared secret, lower-case hex, in header `X-Provider-Signature`, and verifies
with `MessageDigest.isEqual` (constant time). The secret is generated per start into `.run/webhook-secret` and reaches the JVM only through the
environment (see [12 Security](12-SECURITY.md)). `WebhookProcessor.process` runs these checks in this order, each answering a different result:

| Order | Check | Answer |
|---|---|---|
| 1 | provider not enabled | 404 `unknown_provider` |
| 2 | signature missing or not verifying | 401 `webhook_signature_invalid` |
| 3 | body not a JSON object with exactly `eventId`, `merchantRef`, `event` (strings), `event` one of three values, ids match their regexes | 400 `invalid_webhook` |
| 4 | payment unknown | 404 `payment_not_found` |
| 5 | `eventId` already seen for this provider | 200 `duplicate` (event `webhook.duplicate`) |
| 6 | payment's provider is not the one in the URL | 200 `ignored`, reason `provider_mismatch` |
| 7 | payment already in the target status | 200 `ignored`, reason `already_applied` |
| 8 | state does not accept the trigger (`payment.succeeded` is `PROVIDER_SUCCESS`, `payment.declined` is `PROVIDER_DECLINE`, `payment.failed` is `PROVIDER_FAILURE`) | 200 `ignored`, reason `illegal_transition` |
| 9 | otherwise | 200 `applied` (event `webhook.applied`) |

Event ids are remembered per provider in a set; `Set.add` is atomic, so of two concurrent deliveries of one event id exactly one proceeds. Proved by
`WebhookSignerTest` (6), `WebhookTest` (12), `WebhookApiTest` (8, PREDICTED to pass) and S05-09. Limits (defect 3): one shared secret for all providers,
no timestamp or replay window, an unbounded id set, so a replayed message with a NEW event id would be processed again if the state accepted it (it
usually will not: a SUCCEEDED payment ignores a second success). A subtle detail to verify when reading: the id is added to the seen set before the
transition is applied, so an unexpected runtime exception between the two would consume the id without applying the event.

**When NOT to use it.** A callback with no authentication, or authenticated by a static URL secret only, is not a safe design; if the provider offers a
polling API and low volume, reconciliation alone is simpler.

## 3.4 Concurrency design: where locks live and where they must not

**In a kid's words.** One cashier per till. You queue to put your item in the basket (short), but you never make everyone wait while you phone your mum
to ask if you can afford it.

**Precisely.** Keep critical sections small, never call foreign or slow code while holding a lock, and decide a fixed order if two locks can ever be
held together.

| Lock | Where | Protects | Held across a remote call? |
|---|---|---|---|
| Payment monitor (`synchronized` on the instance) | `Payment` mutators and multi-field readers; `Transitions.apply` takes it only around `from`, `apply`, failure code | status, event history, refunds; wakes `awaitSettled` | No: `Payment` calls no provider and no listener |
| Per-order lock | `PaymentService.createUnderOrderGuard` | guard check plus payment creation as one step | No: charge happens after release |
| Per-payment refund lock (`ReentrantLock`) | `PaymentService.refund` | serialises refunds of ONE payment | YES, across `provider.refund` (brief-mandated; known defect 18) |
| Idempotency entry monitor | `IdempotencyRegistry.complete/abandon` | "complete or abandon, exactly once" | No |
| Event bus | `CopyOnWriteArrayList`, atomics | subscriptions, counters | listeners run on the publisher thread, outside any payment monitor |

The order of acquisition never cycles: the order lock is taken first and, inside it, only payment monitors are touched for a read; the refund lock is
taken first and, inside it, only payment monitors; no code holding a payment monitor takes another lock. `Transitions` announces events AFTER releasing the
monitor, because a listener may be slow, and `PaymentEventBus.publish` swallows listener exceptions. Reset (lab only) is not atomic against in-flight
requests (defect 19).

**When NOT to use per-resource locks.** A single instance with in-memory state is an assumption (defect 1); across instances these locks protect
nothing and need a database constraint or a distributed lock.

## 3.5 SOLID mapped to real classes (with the honest gaps)

**In a kid's words.** Five house rules for a tidy workshop: each tool has one job, you add tools without rebuilding the bench, any hammer can replace
another hammer, you do not hand a carpenter a toolbox with tools he will never use, and the bench depends on "a hammer", not on one brand.

| Principle | Statement | Where it shows in PayPlay | Honest gap |
|---|---|---|---|
| S: Single Responsibility | one reason to change | `PaymentService` orchestrates; `WebhookProcessor`, `Reconciler`, `Transitions`, `PaymentStore`, `RequestValidation`, `ViewMapper`, `Errors` each own one concern; an adapter only translates | `PaymentService` still holds pay, refund, queries and provider listing (about 435 lines); it is the use-case controller, not a one-method class |
| O: Open/Closed | open for extension, closed for modification | add `ZenPayBlueprint` and `ZenPayAdapter` and the core, `ProviderFactory` and `PaymentService` change by zero lines (S05-01, `ExtensibilityTest`) | `scripts/start.sh` validates `--providers` against a hard-coded list of four names; the true source is `ProviderFactory.availableNames()`; `LegacyPaymentProcessor.providers()` is a fixed literal on purpose |
| L: Liskov Substitution | a subtype keeps the supertype's promises | `AbstractProviderAdapter.charge` is `final`; one contract suite runs against every adapter | `UpiNetAdapterContractTest` skips 2 of 14 contract tests because UPI has no `timeout` or `late` keyword (item 21): the contract is not literally identical for the asynchronous provider |
| I: Interface Segregation | small, role-specific interfaces | `ChargePort`, `RefundPort`, `StatusPort` are separate; `PaymentProvider` composes them | consumers today receive the full `PaymentProvider` (the `Reconciler` needs only `StatusPort`); the segregation is available, not yet exploited |
| D: Dependency Inversion | depend on abstractions, not on details | `core` imports ports, `ProviderRegistry`, a `RoutingStrategy` and the domain; never `provider.vendor`; the simulators call `WebhookEmitter`, not the engine; `ArchitectureRulesTest` makes it executable | `provider` and `provider.vendor` form a package cycle that the test allows (defect 25) |

SOLID is a set of heuristics, not laws. The point of the table is that each row names a class you can open and a test or scenario that exercises it.

## 3.6 GRASP mapped to real classes

GRASP (General Responsibility Assignment Software Patterns) answers "which class should do this?".

| GRASP pattern | Question it answers | PayPlay class and why |
|---|---|---|
| Information Expert | Who has the data to do it? | `Payment.refundable()` and `addRefund` (the payment knows its amount and refunded total); `PercentFee` and `FlatFee` (each fee class knows its own formula) |
| Creator | Who creates object X? | `PaymentService` creates `Payment` (it holds the order, the key and the fingerprint at that moment); `ProviderFactory` creates providers |
| Controller | Who receives the system event? | `PaymentService` is the use-case controller behind `PaymentFacade`; `api.PaymentController` is a thin web-side controller that only parses and maps |
| Low Coupling | How do we keep dependencies few? | `core` knows ports only; the web layer talks to `PaymentFacade` only (`ArchitectureRulesTest`) |
| High Cohesion | Does the class do one kind of thing? | the eight state classes, `WebhookSigner` (only HMAC), `OrderCatalog` (only the fixture orders) |
| Polymorphism | How do we handle alternatives by type? | `PaymentState` objects instead of `if (status)`; `MethodHandler` instead of `if (method)`; `FeePolicy` instead of a fee switch |
| Pure Fabrication | What if no domain concept fits a technical need? | `IdempotencyRegistry`, `PaymentEventBus`, `Transitions`, `PaymentStore`: not business ideas, they exist to keep the others simple |
| Indirection | How do we decouple two things? | `WebhookEmitter` between simulator and engine, `SwitchableRouting` between orchestration and strategies, `config.ServiceBeans` between everyone |
| Protected Variations | How do we shield against change? | the `port` package and `ProviderResult` hide four vendors' differences; `ProviderCapabilities` hides which methods and fees a provider has |

`GET /lab/patterns` lists the 11 groups (Strategy, Factory, Adapter, Decorator, Observer, Builder, State, Template Method, Dependency
Inversion, SOLID, GRASP) with the fully qualified classes of each and `"exists":true|false` per class, checked with `Class.forName`, so the claim "every
pattern has code" is itself executable (S05-11, `PatternCatalogTest`; check C-20 for the lookup inside the Spring Boot fat jar, verify on the Mac).

## 3.7 Dependency Inversion as an executable rule

**In a kid's words.** A building rule: the kitchen may use the plumbing, but the plumbing must never walk through the kitchen. An inspector walks round
and reads the blueprints.

**Precisely.** Architecture degrades by small convenient imports. A rule nobody checks is a wish. `ArchitectureRulesTest` is a plain JUnit test (no
ArchUnit, no library) that reads `src/main/java` text with `java.nio` and extracts every `com.senior.payplay.<package>.<Class>` reference, whether it is
an `import` line or a fully qualified name in code (comment lines are skipped), then asserts:

| Rule | Test method (7 tests in the class) |
|---|---|
| the source tree exists, each checked package has files, at least one reference is recognised (so no rule can pass vacuously) | `theSourceTreeIsPresentAndEveryCheckedPackageHasFiles` |
| `domain` and `domain.state` import only each other | `domainAndDomainStateImportNothingFromOtherProjectPackages` |
| `core` (with sub-packages) does not import `provider.vendor`, `legacy`, `api`, `config`, `lab` | `coreDoesNotKnowVendorsLegacyTheWebLayerConfigurationOrTheLab` |
| `port` imports only `domain` and `provider.fee` | `portImportsOnlyDomainAndTheFeePolicies` |
| `provider.vendor` imports nothing from `core`, `api`, `legacy` | `vendorSimulatorsKnowNeitherCoreNorTheWebLayerNorLegacy` |
| `api` imports nothing from `provider.vendor` or `legacy` | `theWebLayerDoesNotReachIntoVendorsOrLegacy` |
| the extractor itself sees imports and qualified names and skips comments | `theReferenceExtractorSeesImportsAndQualifiedNamesAndSkipsComments` |

PREDICTED to pass, not executed. It is a text scan, not a bytecode analysis: it cannot see reflection, and it does not forbid the `provider` and
`provider.vendor` cycle (defect 25). To see it bite, add one line `import com.senior.payplay.provider.vendor.CardCoClient;` to a file in `core`, run
`bash scripts/test.sh --class ArchitectureRulesTest` and expect a failure naming that file and line (PREDICTED), then remove the line (Day 6 of
[16 Daily lessons](16-DAILY-LESSONS.md)). The ADR is [adr/ADR-010-dependency-inversion-ports-and-architecture-test.md](adr/ADR-010-dependency-inversion-ports-and-architecture-test.md).

## 3.8 Change cost: the reason for all of it

**In a kid's words.** Two houses. In one, every wall is load-bearing, so moving a door means rebuilding the floor. In the other, rooms plug in. Rooms cost
more at the start, and you only win if you really move rooms later.

**Precisely.** The value of a design is measured by the cost of the changes it makes cheap, minus the cost of its own indirection. Make that visible with
a static scan and a concrete list of files touched.

| Change | In the legacy engine | In the refactored engine |
|---|---|---|
| Add a card provider | new branch in `pay` (new vendor import, inline fee, inline status mapping), new branch in `refund`, edit the fixed list of `providers()`, edit tests | new vendor classes under `provider.vendor` (the adaptee), one `*Adapter`, one `*Blueprint`; 0 lines in `core`; add the name to `payplay.providers.enabled` |
| Add a payment method | new `else if` in `pay` and in `refund`, another regular expression | one `MethodHandler` plus one `register` line, and a provider whose capabilities include the method |
| Change a fee rule | edit the inline arithmetic in the branch | change or add a `FeePolicy` |
| Change what a timeout means | edit every branch that has a `catch (TimeoutException ...)` (three copies) | change `TimeoutGuardProvider` and `AbstractProviderAdapter.failure` once |
| Add a reaction to every payment (an alert) | edit `pay` | one `PaymentListener`, one `subscribe` |

The lab command `bash scripts/tool.sh changecost --root .` prints counts of files, lines, branch tokens, provider-name mentions and vendor imports for
`core`, `legacy` and `provider`. PREDICTED shape: `core_provider_mentions=0` and `core_vendor_imports=0` (a case-insensitive text search of `core` for
the four provider names finds nothing at generation time), `legacy_provider_mentions` clearly above 0 (27 source lines of the legacy class mention a
provider name when counted by lines), `legacy_vendor_imports` above 0. The line and branch counts are REPORT ONLY: the refactored side has MORE files
and MORE lines in total (the `provider` group is the cost of the indirection), and the scan counts comments and string literals too. Do not read a
smaller number as "better"; read `core_provider_mentions=0` as "the orchestration does not know any vendor". S05-06 and S05-01 print the numbers; record yours
in your own notes (nothing here was run).

## 3.9 When each pattern does NOT earn its place

A study project shows every pattern on purpose; a real three-provider gateway would use fewer (known defect 13). Use this table as a judgement drill: for each pattern,
what is the smallest trigger that justifies it, and what would you do instead today?

| Pattern here | Smallest justifying trigger | What a small real gateway might do instead |
|---|---|---|
| Strategy for methods | a third method with its own grammar and mask | a `switch` in one validator class |
| Strategy for fees | two or more genuinely different formulas | one fee field per provider |
| Strategy for routing | business wants to change routing without a deploy | one fixed rule in the service |
| Factory + Blueprint | providers owned by different teams or per-environment lists | a map in a configuration class |
| Adapter | any foreign API you cannot change | none: this one is almost always needed |
| Template Method | shared error policy that subclasses must not bend | a helper called by each adapter |
| Decorator (guard, metrics) | the same cross-cutting rule for four or more providers | one wrapper method in the caller |
| Observer | several independent reactions and growth expected | direct calls to two collaborators |
| Builder (`PaymentRequest`) | more than about five optional or confusable fields | a record with a compact constructor |
| State classes | per-state behaviour, large table | an enum plus an `allowed` map (still tested over all cells) |

What is NOT optional, whatever the size: idempotency keys, the order guard, an explicit UNKNOWN state, failover only on NOT_PROCESSED, authenticated
and deduplicated callbacks, and a bounded wait. Those are correctness, not style.

---

## Tier 3 worked examples (ILLUSTRATIVE, hand-computed from the code)

### A1. The late card, millisecond by millisecond (S05-05 part 1, guard 300 ms in the scenario, 800 ms by default)

Use the default guard of 800 ms. `POST /api/v1/payments`, order O1, CARD, `tok_card_late_001`, key K.

| t (ms, PREDICTED) | What happens |
|---|---|
| 0 | validation passes; claim fresh; `PAY-000001` created (CREATED); `payment.created` published; `SENT` applied (PENDING); `cardco` guard submits the call |
| about 0 | the CardCo simulator RECORDS the approved charge (vendor `charges` becomes 1), then sleeps until 1500 |
| 800 | the guard's `future.get(800 ms)` times out; `future.cancel(true)` interrupts the sleep; result UNKNOWN `provider_timeout` |
| 800 | `applyOutcome` applies `PROVIDER_TIMEOUT`: PENDING to UNKNOWN; claim completed; answer `202`, `status` UNKNOWN |
| later | replay with K: `200`, still UNKNOWN; a new key for O1: 409 `payment_in_progress` |
| on reconcile | `queryStatus("PAY-000001")` answers APPROVED; trigger `RECONCILED_SUCCESS`: UNKNOWN to SUCCEEDED; `ReceiptListener` issues `RCT-000001` |

Event history from `GET /api/v1/payments/PAY-000001/events`: seq 1 CREATED to PENDING (SENT), seq 2 PENDING to UNKNOWN (PROVIDER_TIMEOUT), seq 3 UNKNOWN to
SUCCEEDED (RECONCILED_SUCCESS). The vendor charged once, the gateway agrees after reconciliation, `ledgerMismatches` is empty. The prediction would be
wrong if the vendor simulator recorded AFTER its sleep (then charges would be 0 and the payment would reconcile to FAILED); S05-05 diagnoses exactly that.

### A2. Fail fast, fail over, and the double charge that failover would have caused

Setup: `bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay --routing FAILOVER`, lab call `POST /lab/vendors/cardco/mode?mode=DOWN`.

1. Card `tok_card_ok_001`: candidates `[cardco, zenpay]`. cardco throws its connection exception, the adapter answers NOT_PROCESSED `provider_down`, a next
   candidate exists, event `payment.failover` ("cardco->zenpay after provider_down"), zenpay answers APPROVED: SUCCEEDED with `provider` `zenpay`. Vendor
   ledgers: cardco `charges` 0, zenpay 1. History: `SENT` once.
2. The same under `BY_METHOD`: one candidate, NOT_PROCESSED on the last candidate, `PROVIDER_FAILURE`, status FAILED with `failureCode` `provider_down`,
   cardco charges 0: the customer may retry later, nothing was charged.
3. Counterfactual with `tok_card_late_001` (cardco UP): cardco records 99900 and answers late; the guard says UNKNOWN. If the loop failed over on UNKNOWN,
   zenpay would also charge 99900: vendor total `2 x 99900 = 199800` for one order, INR 1998.00 instead of 999.00. The code stops at UNKNOWN, so zenpay
   `charges` stays 0 (S05-04 asserts it).
4. A declined card (`tok_card_decline_001`) is DECLINED, never failed over.

### A3. Three deliveries of the same UPI callback, plus a forgery

Payment `PAY-000001` is a PENDING UPI payment on `upinet`. Events (bodies are fictional; the signature is computed by `WebhookSigner` with the per-start secret):

| Delivery | Event id | Event | Signature | Answer | Effect |
|---|---|---|---|---|---|
| 1 | `evt-1-PAY-000001` | `payment.succeeded` | valid | 200 `applied` | PENDING to SUCCEEDED, `RCT-000001` issued |
| 2 | `evt-1-PAY-000001` | `payment.succeeded` | valid | 200 `duplicate` | nothing; `webhook.duplicate` published |
| 3 | `evt-2-PAY-000001` | `payment.failed` (late, from another retry chain) | valid | 200 `ignored`, reason `illegal_transition` | status stays SUCCEEDED; `webhook.ignored` published |
| 4 | any | any | wrong | 401 `webhook_signature_invalid` | nothing, not counted as seen; `webhooks.rejected` increments |

Receipts issued: still 1 (`receipts.issued`). The flat stat keys to read are `webhooks.applied`, `webhooks.rejected` and `receipts.issued` (S05-09,
S05-10). Why 200 for delivery 3: a non-2xx would make a real provider retry for ever; the audit event records why nothing happened.

### A4. Refund arithmetic and the cumulative guard

O1 paid, 99900 captured. Refund 1 (30000): payment SUCCEEDED to PARTIALLY_REFUNDED, `refundedAmount` 30000, refundable 69900, `201` with `RFD-000001`.
Refund 2 (70000): amount above refundable, 422 `refund_exceeds_captured`; the claim is abandoned so nothing is stored. Refund 3 (69900): total reaches
99900, trigger `REFUND_FULL`, status REFUNDED, `201`. Refund 4 (1): status REFUNDED is not SUCCEEDED or PARTIALLY_REFUNDED, 409 `invalid_refund_state`
(the state check comes before the amount check). Replaying refund 1 with the same key: `200`, `Idempotent-Replay: true`, the vendor refund total unchanged
(the vendor dedupes by `refundRef`). The legacy engine checks only `0 < amount <= original` per call, so two refunds of 99900 are both accepted and
`refunded` reaches 199800 on a 99900 payment (S05-08 versus the legacy tests).

### A5. Add ZenPay: the touch list (S05-01)

| Piece | Touched for ZenPay | Core lines changed |
|---|---|---|
| Vendor simulator and its own shapes | `ZenPayClient`, `ZenPayOrder`, `ZenPayResult`, `ZenPayRefundOrder`, `ZenPayConnectionException` in `provider.vendor`, plus one accessor in `VendorSimulators` | 0 |
| Adapter | `ZenPayAdapter extends AbstractProviderAdapter` (card grammar, `FlatFee(1000)`) | 0 |
| Recipe | `ZenPayBlueprint` (`@Component`, found by scan) | 0 |
| Configuration | `payplay.providers.enabled=cardco,upinet,walletly,zenpay` or `start.sh --providers ...` | 0 |
| Script validation | the name list in `start.sh` (a convenience copy, see 3.5) | 0 |

Predicted effect: `GET /api/v1/providers` lists four names ascending (cardco, upinet, walletly, zenpay); a payment with `"provider":"zenpay"` is `201`
SUCCEEDED with `provider` zenpay and zenpay `charges` 1; in the default three-provider run the same hint is 400 `unsupported_provider`. The prediction
would be wrong if component scanning did not pick up the blueprint (check C-17) or if `start.sh` rejected the name.

---

## Self-test before you move on

1. Name the five provider outcomes and say which one allows failover and why only that one.
2. Draw the state table from memory: 19 accepted cells of 80; say which cell UNKNOWN lacks compared with PENDING (`PROVIDER_TIMEOUT`).
3. Explain the difference between the idempotency key, the fingerprint and the order guard in one sentence each.
4. Say what `waitMs` changes and what it costs; give the Little's law arithmetic with your own assumed rate.
5. Name two things in this project that are over-engineered for its size and the trigger that would justify them (section 3.9).

## What this guide does not teach

Retries with backoff and circuit breakers (a later week), durable storage and multi-instance idempotency (defect 1), authorisation and capture, multiple
currencies, chargebacks, fraud checks, 3-D Secure (defect 5), real network timeouts and TLS to a vendor (defect 2), and scheduled reconciliation with
alerts (defect 4). Each is listed in [17 Verification](17-VERIFICATION.md) section 8; the relevant decisions are in [adr/README.md](adr/README.md) and
[22 Decision defence](22-DECISION-DEFENSE.md). The cloud mapping of the pieces is in [14 Cloud mapping](14-CLOUD-MAPPING.md) and the migration story in
[21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md).

