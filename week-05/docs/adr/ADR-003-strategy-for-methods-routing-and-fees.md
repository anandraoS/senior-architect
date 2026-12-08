# ADR-003: Strategy for payment methods, provider routing and fees

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The strategy tests, the runtime routing switch (S05-02) and the change-cost scan (S05-06) are PREDICTED to pass or print the stated values, not run. Limit: 17 section 8 item 13 (pattern density is for teaching; OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-money-as-long-minor-units-inr-only.md), [ADR-004](ADR-004-factory-and-registry-for-provider-creation.md), [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md), [ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md), [ADR-013](ADR-013-failover-only-on-not-processed.md), [ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md).

## Context

### Business context

The shop sells with cards, UPI addresses and wallets. Each method has its own input rule (a card token is not a UPI address), each provider prices a payment differently (2 percent, 1 percent, flat INR 10, free), and as soon as a second card provider exists someone must decide which one gets the payment: the first by name, the cheapest, or the next one when the first is down. Written as nested `if (method.equals("CARD")) ... else if ("UPI") ...` these rules grow into one method that nobody dares to touch. Operations also want to change the routing rule without a deploy.

### Functional requirements

- Three methods with three instrument grammars (fictional tokens only): CARD `^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$`, UPI `^(ok|slow|fail|never)([0-9]{3})@payplay$`, WALLET `^wal_(ok|low|timeout|late|error)_[0-9]{3}$`; masks `***001` (card, wallet) and `***001@payplay` (UPI); a 16-digit PAN-like value is `invalid_instrument` and is never echoed.
- Routing modes `BY_METHOD` (default, one candidate: the first capable provider ascending by name), `FAILOVER` (every capable provider ascending by name), `LOWEST_FEE` (one candidate: the lowest `feeFor(amount)`, ties by name). A provider hint always routes to that provider alone, in every mode. The mode is switchable at run time (`POST /lab/config?routing=`).
- Fee policies `PercentFee(basisPoints)` and `FlatFee(minor)` ([ADR-002](ADR-002-money-as-long-minor-units-inr-only.md)); a provider declares its policy in its capabilities.
- The orchestration `PaymentService` must not contain a method name or a provider name.

### Non-functional requirements

- A new method, routing rule or fee schedule must be addable without editing the payment orchestration (Open/Closed) and testable in isolation with a small table.
- A routing decision must be deterministic (ascending by name) and race-free while the mode is being switched.
- Rules must be visible to the reader: the set of strategies is listed in one place per family.

### Constraints

- No rules engine, no expression language, no reflection: plain classes and `EnumMap`.
- The routing strategy only supplies an order; whether the core moves on to the next candidate is the core's decision ([ADR-013](ADR-013-failover-only-on-not-processed.md)).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Strategy interface per variation point: `MethodHandler`, `RoutingStrategy`, `FeePolicy`, each with small implementations and a lookup or a switchable wrapper (chosen) | Yes | Each rule is one small class with its own table test; the orchestration depends on three interfaces. Cost: more types (about 15 classes for what the legacy class does in one method) and a lookup that still has a hard-coded registration list. |
| B. `switch` or `if` on the method and the provider name inside `PaymentService` (the coupled baseline) | Yes | Fewest classes, readable for three methods. Every new provider or rule edits the same method and risks the others; the lab keeps this as `LegacyPaymentProcessor` and measures it (`changecost`). |
| C. Enum with abstract methods (`PaymentMethod.CARD { validate... }`) | Yes | Compact and compile-checked; but the enum then owns grammars and masking, `domain` would hold presentation-like rules, and fee or routing would still need another mechanism. |
| D. Table-driven configuration (regex and fee in properties or a map) | Yes | Changing a grammar needs no code, but a fee that is not a pure percentage (tiers, caps) cannot be expressed, and a typo in a regex fails at run time instead of in a test. Reasonable for grammars alone. |
| E. A rules engine or scripting language for routing | Yes | Maximum flexibility for operations; far beyond the need of three modes, adds a dependency and a way to ship an untested rule. |

Selection criteria, in order: (1) the orchestration contains no method or provider name, (2) each rule has an isolated, table-driven test, (3) deterministic and race-free selection at run time, (4) no dependency, (5) honest cost in classes.

## Decision

Option A, three strategy families.

1. Payment method: `core.method.MethodHandler` (`method()`, `validate(String)`, `mask(String)`), implemented by `CardHandler`, `UpiHandler`, `WalletHandler` through the shared `RegexMethodHandler` (validation fixed and `final`, masking is the hook: a small Template Method). `MethodHandlers` is the registry (an `EnumMap` filled in its constructor). `PaymentService.validate` asks `methods.of(method)` and never switches on the method.
2. Routing: `provider.routing.RoutingStrategy.route(RoutingRequest)` returns ordered candidates. `ByMethodRouting`, `FailoverRouting` and `LowestFeeRouting` share the hint rule in package-private `RoutingSupport.hinted` (one copy instead of three). `SwitchableRouting` holds an `EnumMap<RoutingMode, RoutingStrategy>` of the three immutable strategies and one `volatile RoutingMode`; `route` reads the mode once, so a concurrent switch never yields a mixture. `RoutingMode.parse` accepts exact upper-case names only.
3. Fee: `provider.fee.FeePolicy.feeFor(long)` plus `description()`; `FlatFee` and `PercentFee`. A provider carries its policy in `ProviderCapabilities.fee()`; routing and the `PaymentView.fee` field read it, never a provider name.

The call site in the core shows the decoupling:

```java
List<PaymentProvider> candidates = List.copyOf(
        routing.route(new RoutingRequest(method, amount, Optional.ofNullable(hint))));
long fee = candidates.get(0).capabilities().fee().feeFor(amount);
```

The coupled baseline does the same work as `if (method.equals("CARD")) { ... fee = amount * 200 / 10000; ... } else if (method.equals("WALLET")) { ... }` in `LegacyPaymentProcessor` (one class, 414 lines as generated).

SOLID and GRASP mapping (honest about the limits):

| Principle | Where | Limit |
|---|---|---|
| Open/Closed | A new fee policy is one class; a new routing rule is one class | A new method needs a `PaymentMethod` constant, a handler class and one `register` line in `MethodHandlers`; a new routing mode needs a `RoutingMode` constant, a class and one line in the `SwitchableRouting` constructor. Closed for the orchestration, not for the registry |
| Liskov | Every `RoutingStrategy` returns a possibly empty ordered list and honours the hint; every `FeePolicy` is pure | Enforced by `RoutingStrategiesTest` for the hint rule in every mode |
| Information Expert | `MethodHandler` owns the grammar and the mask; `ProviderCapabilities` owns methods, asynchronous flag and fee | none |
| Polymorphism, Protected Variations (GRASP) | The variation points sit behind three interfaces | The set of variation points was chosen by the author, not discovered |
| Single Responsibility | Handlers validate and mask only; routing chooses only; fee prices only | `PaymentService` still owns the order of the steps |

## Rejected alternatives and reasons

- B: right as a measured baseline and for a one-method prototype; wrong as a target because every change edits the same method. It stays in the lab as the anti-example ([ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md)).
- C: would put grammars into the `domain` enum and still leave routing and fees open.
- D: right for grammars if operations must change them without a release; wrong for fees that are not a pure rate and for any rule that needs a unit test per case. It is the production step for instrument grammars only.
- E: a risk (an untested rule in production) for no benefit at three modes.

## Consequences

### Positive

- `PaymentService` contains no method name and no provider name (S05-01 asserts `core_provider_mentions` 0 by a static scan). Adding ZenPay or switching to `LOWEST_FEE` changes no core line.
- Each rule has a table test: `MethodHandlersTest` (grammars and masks), `FeePolicyTest` (1998, 999, flat 1000, round down), `RoutingStrategiesTest` (14 cases including ties, hints, an unknown hint, a method nobody serves).
- Operations can switch routing at run time (`POST /lab/config?routing=`), and `POST /lab/reset` puts it back to `BY_METHOD`.
- The hint rule exists once; a strategy that forgets it fails a test in every mode.

### Negative

- About 15 small classes and three interfaces where the baseline has one method: the cost of indirection is real for a team of one (item 13). Reading the flow means jumping between `PaymentService`, `RoutingStrategy` and `ProviderCapabilities`.
- The registries are still lists in code (`MethodHandlers` constructor, `SwitchableRouting` constructor), so the pattern is open for new strategy classes but not for a plugin without a code edit.
- Routing sees only method, amount and hint. It cannot yet use success rate, latency or a merchant setting; adding an input changes `RoutingRequest` and every strategy.
- `LOWEST_FEE` compares fees only: a cheaper provider that is slower or less reliable still wins. `FAILOVER` only orders candidates; it does not decide when to move on.
- The recorded fee is the first candidate's and is not updated after a failover.

## Risks and failure modes

- A strategy that returns the same provider twice in `FAILOVER` would charge it twice after a `NOT_PROCESSED` (the registry returns each provider once; a new strategy must too).
- A `SwitchableRouting.setMode` call racing with routing is safe (single volatile read, immutable strategies, `switchingModesWhileRoutingNeverYieldsAMixedOrFailingAnswer`); a strategy that holds mutable state would break that argument.
- A grammar that is too wide lets a malformed instrument reach a vendor: the PAN-like test (`aPanLikeInstrumentIsRejectedAndNeverEchoed`) guards the existing three.
- Strategy count is a smell in a real small gateway (item 13): keep a strategy only while it has two real implementations or a run-time switch.

## Operational burden

One run-time knob: routing mode, set at start by `payplay.routing` (`start.sh --routing`) or live by `POST /lab/config?routing=BY_METHOD|FAILOVER|LOWEST_FEE` in lab mode, visible in `GET /lab/config` and `GET /lab/stats`. `GET /api/v1/providers` shows each provider's methods, mode and fee text.

## Reversibility

HIGH. The three interfaces are the seam; collapsing a family into a `switch` is local to its package, and growing one (a rules table, a score-based router) replaces one class behind `RoutingStrategy`.

## Evidence and verification

- Tests (PREDICTED to pass, not run; counts are declared `@Test` methods): `MethodHandlersTest` (6, e.g. `cardGrammarAcceptsTheSixKeywordsWithThreeDigits`, `masksKeepOnlyTheLastThreeCharactersOrDigits`, `maskingAnInvalidInstrumentIsRefusedInsteadOfLeakingIt`), `FeePolicyTest` (6), `RoutingStrategiesTest` (14: `byMethodPicksTheFirstCapableProviderByNameEvenWhenAnotherIsCheaper`, `lowestFeePicksZenpayForOrderO1WhenItIsEnabled`, `lowestFeeStaysWithCardcoWhenZenpayIsNotEnabled`, `lowestFeeTiesGoToTheFirstNameAscending`, `aProviderHintWinsInEveryModeAndIsAlone`, `switchableRoutingStartsInItsInitialModeAndSwitchesAtRuntime`, `switchingModesWhileRoutingNeverYieldsAMixedOrFailingAnswer`), `ExtensibilityTest.aPaymentIsRoutedThroughSwitchableRoutingToTheNewProviderWithoutChangingTheCore`, `FailoverTest` (`withoutFailoverRoutingOnlyTheFirstProviderIsTried`, `aProviderHintRoutesToThatProviderAloneEvenWhenItIsDown`), `PaymentValidationTest` (`aPanLikeInstrumentIsRejectedAndNeverEchoed`, `noRoutingCandidateIsUnprocessable`), `LabApiTest.theRoutingModeSwitchesAtRuntimeAndBadRequestsAreRejected`, `PatternCatalogTest` (`everyListedClassExistsAndTheExistenceCheckIsReal`; the catalogue's Strategy group names 13 classes).
- Scenarios: S05-02 (fees 1998, 0, 999; invalid instruments; `LOWEST_FEE` with and without zenpay; a hint wins in every mode), S05-06 (`changecost` prints `legacy_branches` and `core_branches`; PREDICTED: the legacy column is clearly larger, values REPORTED, not asserted beyond `legacy_provider_mentions` > 0 and `core_provider_mentions` 0), S05-11 (pattern catalogue).
- Checks pending: C-16 (`changecost` source scan paths and token counting) and C-20 (`/lab/patterns` inside the fat jar) in [17-VERIFICATION](../17-VERIFICATION.md) section 4.
- The branch and line counts from `changecost` are indicative, not a quality metric; no count is claimed before the scenario ran.

## Migration trigger

Reconsider if: routing needs live inputs (success rate, latency, merchant preference): add them to `RoutingRequest` or a context object and keep strategies pure; a rule must change without a release (move instrument grammars to configuration, option D, with a test per entry); only one implementation per family remains for a long time (inline it, item 13); a routing decision must be explained to a merchant (record the chosen strategy in the payment event detail).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (design patterns and principles), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-13 in-process structure, D-18 resilience controls)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Known limitations: [17 section 8 item 13](../17-VERIFICATION.md), [item 2](../17-VERIFICATION.md), [item 6](../17-VERIFICATION.md)
