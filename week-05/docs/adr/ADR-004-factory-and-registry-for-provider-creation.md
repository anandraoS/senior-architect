# ADR-004: Factory with blueprints and an immutable registry for provider creation

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The factory, registry and extensibility tests and scenario S05-01 are PREDICTED to pass, not run. Limits: 17 section 8 items 2, 13 and 25 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [ADR-003](ADR-003-strategy-for-methods-routing-and-fees.md), [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md), [ADR-006](ADR-006-decorators-for-timeout-and-metrics.md), [ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md).

## Context

### Business context

The shop wants a fourth payment provider, ZenPay, because it is cheaper for cards. In a gateway built on conditionals the new vendor means edits inside the payment code and a new chance to break CardCo, UpiNet and Walletly. The business wants "add a provider" to be a small, reviewable change, switchable per environment by a configuration list, with the old providers untouched. The spec for the week says exactly this: add a provider without changing core orchestration.

### Functional requirements

- Providers are selected by name from `payplay.providers.enabled` (default `cardco,upinet,walletly`; `zenpay` only when listed). `GET /api/v1/providers` shows the enabled ones ascending by name with methods, mode and fee text.
- A name that is not available must stop the start with a clear message (`StartupChecks`) and must fail `ProviderFactory.build` with `IllegalArgumentException` that lists the available names.
- Every provider handed to the core is `MeteredProvider(TimeoutGuardProvider(adapter))` ([ADR-006](ADR-006-decorators-for-timeout-and-metrics.md)); the assembly happens once, in one place.
- Registry lookups are ordered ascending by name so that routing is reproducible: `find(name)`, `all()`, `supporting(method)`.

### Non-functional requirements

- Adding a provider must change no existing production class (Open/Closed); the proof should be a test, not a promise.
- A blueprint must be unit-testable without Spring.
- A misconfigured blueprint (duplicate name, a provider whose `name()` differs from its blueprint) must fail early and loudly.

### Constraints

- Component scan is how Spring Boot finds beans; no extra library; no `ServiceLoader` files to maintain.
- The factory owns the executor of the timeout guards and must shut it down.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. A `ProviderBlueprint` per provider (a `@Component`), a `ProviderFactory` that receives `List<ProviderBlueprint>`, builds only the enabled names, decorates them, and returns an immutable `ProviderRegistry` (chosen) | Yes | A new provider is one blueprint plus one adapter; discovery by component scan; the factory is plain Java and unit-testable (`ProviderFactoryTest`, `ExtensibilityTest` builds an extra blueprint by hand). Cost: one extra interface and one class per provider. |
| B. One `@Bean` per provider guarded by `@ConditionalOnProperty` in a configuration class | Yes | Familiar Spring idiom, no factory class. A new provider edits `ServiceBeans` (a shared file), the decoration has to be repeated per bean, and the unit test needs a Spring context. |
| C. Inject `List<PaymentProvider>` directly | Yes | Smallest code. Every discovered provider is active (no enable list), the decorators must be applied by a post-processor, and a test-only provider could leak into a run. |
| D. `java.util.ServiceLoader` with `META-INF/services` | Yes | Real plugin mechanism, fine for separately packaged vendors; a text file to keep in sync, an invisible failure when it is wrong, and no benefit inside one module. |
| E. A static factory method with `switch (name)` | Yes | Trivial to read; every new provider edits it (the exact edit that the week wants to avoid). |
| F. Reflection: class names in properties | Yes | Maximum flexibility; no compile-time check, and a typo becomes a run-time `ClassNotFoundException`. |

Selection criteria, in order: (1) adding a provider changes no existing production class, (2) selection by configuration name with an early failure on a bad name, (3) unit-testable without Spring, (4) decoration assembled in one place, (5) no new dependency.

## Decision

Option A.

- `provider.ProviderBlueprint { String name(); PaymentProvider create(Clock clock); }`: the recipe for one provider. The four implementations `CardCoBlueprint`, `UpiNetBlueprint`, `WalletlyBlueprint` and `ZenPayBlueprint` are `@Component`s that receive `VendorSimulators` by constructor and return their adapter (`new CardCoAdapter(vendors.cardCo())`). The `Clock` argument exists for adapters that need time; none of the four uses it today.
- `provider.ProviderFactory` (an `AutoCloseable`): the constructor takes `List<ProviderBlueprint>`, `ProviderMetrics`, `Clock`, `long timeoutMs` and keeps the blueprints in a `TreeMap` by name (a duplicate name is `IllegalArgumentException`; `timeoutMs` below 1 is rejected). `build(List<String> enabledNames)` builds each distinct name once (a `LinkedHashSet`), rejects an unknown name with a message listing `availableNames()`, rejects a blueprint whose created provider has another name, and wraps the adapter as `new MeteredProvider(new TimeoutGuardProvider(adapter, executor, timeoutMs), metrics)`. It owns one `Executors.newVirtualThreadPerTaskExecutor()`; `close()` calls `shutdownNow()` and waits up to 2 seconds (Spring calls `close()` as the inferred destroy method of the bean).
- `provider.ProviderRegistry`: immutable, sorted ascending by name, duplicates rejected; `find(String)`, `all()`, `supporting(PaymentMethod)`.
- Wiring in `config.ServiceBeans`: `providerFactory(List<ProviderBlueprint>, ProviderMetrics, Clock, PayPlayProperties)` and `providerRegistry(ProviderFactory, PayPlayProperties)` calling `providerFactory.build(props.providers().enabled())`; both `@DependsOn("startupChecks")` where the settings are read. `StartupChecks` also validates the names against the discovered blueprints, so a bad name is reported before the factory is reached.
- ZenPay is always discovered but only built when listed: `bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay`. The core never sees the factory: it receives a `ProviderRegistry` and a `RoutingStrategy`.

The Factory is also used in miniature in the domain: `domain.state.PaymentStates.of(PaymentStatus)` is a switch-without-default lookup of the eight state singletons ([ADR-007](ADR-007-state-pattern-for-payment-lifecycle.md)).

SOLID and GRASP mapping:

| Principle | Where |
|---|---|
| Open/Closed | `ExtensibilityTest` defines a provider `testpay` and its blueprint inside the test file and plugs them into the unchanged `ProviderFactory`, `ProviderRegistry` and `SwitchableRouting`; S05-01 repeats the argument from outside with ZenPay and a static scan (`core_provider_mentions` 0, `core_vendor_imports` 0) |
| Dependency Inversion | The core receives `ProviderRegistry` and ports; only blueprints and adapters know vendors |
| Creator, Pure Fabrication (GRASP) | `ProviderFactory` has the data to create providers (blueprints, metrics, timeout, executor) and keeps creation out of `PaymentService` |
| Single Responsibility | Blueprint: one recipe; factory: selection and decoration; registry: lookup and order |

## Rejected alternatives and reasons

- B: right for two or three providers in an application that already centralises beans; wrong when the week wants "add a provider" to be a new file and not an edit of `ServiceBeans`.
- C: right when every discovered provider should always run and no decoration is needed.
- D: right when vendors are shipped as separate jars by other teams; inside one module it adds an invisible failure mode.
- E: it is the baseline's edit pattern.
- F: loses compile-time safety for no benefit.

## Consequences

### Positive

- A provider is added by two new classes and a name in a list. No existing production class changes; `ProviderFactoryTest` and `ExtensibilityTest` demonstrate it without a Spring context.
- Misconfiguration fails at start with the available names printed (`anUnknownNameFailsAndTheMessageNamesTheAvailableOnes`, `duplicateBlueprintNamesAreRejected`, `aBlueprintWhoseProviderHasAnotherNameIsRejected`).
- The decorator chain is assembled in one place; no caller can forget the timeout guard or the metrics.
- `GET /api/v1/providers` makes the registry visible to a user and to scenario S05-01.

### Negative

- Three concepts (blueprint, factory, registry) for what a `Map<String, PaymentProvider>` would hold in a small gateway (item 13).
- Packages `provider` and `provider.vendor` form a cycle: the blueprints import `VendorSimulators`, and the vendor simulators import `WebhookEmitter` from `provider`; `ArchitectureRulesTest` allows it (item 25). A stricter split would move `WebhookEmitter` into `port`.
- `ProviderFactory` leaks its executor if its constructor throws after the field initialiser (failing-constructor tests only, item 25).
- The enabled list is fixed at start; enabling ZenPay needs a restart (a routing switch is live, a provider switch is not).
- Blueprints are `@Component`s found by scan: a class in the scanned package is active whether or not anyone wanted it, which is why enabling still goes through the list.

## Risks and failure modes

- A blueprint that creates a different instance per call is fine (the factory calls it once per build); one that shares a mutable vendor client between two names would share its ledger. The four share `VendorSimulators` deliberately.
- `ProviderRegistry` is immutable: nothing can add a provider at run time. Intended; changing it needs a new registry plus a swap of the routing reference.
- A provider whose `name()` is not stable would fail the name check at start rather than corrupt routing later.
- A simulated registry says nothing about real vendor onboarding (credentials, certification, webhooks); that is outside the lab (item 2).

## Operational burden

One configuration list. `payplay.providers.enabled` (default `cardco,upinet,walletly`; names cardco, upinet, walletly, zenpay), `start.sh --providers a,b,c`, `GET /lab/config` shows `providersEnabled` and `providersAvailable`. `POST /lab/reset` does not change the enabled providers.

## Reversibility

HIGH. The core only knows `ProviderRegistry`; replacing the factory with Spring conditional beans or `ServiceLoader` changes `ServiceBeans` and the factory class, not `PaymentService`, adapters or tests that use `FakeProvider`.

## Evidence and verification

- Tests (PREDICTED to pass, not run; counts are declared `@Test` methods): `ProviderFactoryTest` (10: `buildCreatesOnlyTheEnabledProvidersAscendingByName`, `availableNamesListsEveryBlueprintAscending`, `aNameListedTwiceIsBuiltOnce`, `everyBuiltProviderIsMetered`, `everyBuiltProviderIsGuardedByTheConfiguredTimeout`, `afterCloseACallIsNotProcessedBecauseTheGuardExecutorIsGone`, `aTimeoutBelowOneMillisecondIsRejected`), `ProviderRegistryTest` (5: `allIsAscendingByNameWhateverTheInputOrder`, `supportingListsTheCapableProvidersAscendingByName`, `theListsAreUnmodifiable`), `ExtensibilityTest` (2), `StartupChecksTest.unknownEmptyOrRepeatedProvidersAreRefused`, `PaymentApiTest.providersListsOnlyTheEnabledProvidersAscending`, `PatternCatalogTest.everyListedClassExistsAndTheExistenceCheckIsReal` (Factory group).
- Scenarios: S05-01 (default: 3 names and a `zenpay` hint is 400 `unsupported_provider`; after the restart: 4 names, O1 paid through zenpay 201 SUCCEEDED, zenpay vendor ledger 1 charge, `changecost`: `core_provider_mentions` 0 and `core_vendor_imports` 0), S05-02 part B (`LOWEST_FEE` picks zenpay when enabled), S05-04 (zenpay as the failover target), S05-11.
- Checks pending: C-17 (`@ConditionalOnProperty` engine switching and the lazy webhook emitter: no bean cycle between `VendorSimulators`, the emitter, the facade, the registry and the blueprints), C-16 (`changecost` scan) in [17-VERIFICATION](../17-VERIFICATION.md) section 4.
- No timing of provider construction or start-up was measured; none is claimed.

## Migration trigger

Reconsider if: providers are packaged by other teams (adopt `ServiceLoader` or a plugin module with a contract test every adapter must pass, see [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md)); providers must be enabled per merchant or per traffic share at run time (a registry that can be swapped atomically plus a feature flag); only two providers will ever exist (inline the factory, item 13); the `provider` and `provider.vendor` cycle becomes a problem (move `WebhookEmitter` to `port`).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (design patterns and principles), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-13 in-process structure, D-14 deployment unit)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 25](../17-VERIFICATION.md)
