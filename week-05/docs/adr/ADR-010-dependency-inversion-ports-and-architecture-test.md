# ADR-010: Dependency inversion through ports, one facade seam, a composition root, and an executable architecture test

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. `ArchitectureRulesTest` (7 tests) and the other tests named below are PREDICTED to pass, not run. Limits: 17 section 8 items 13 and 25 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-strategy-for-methods-routing-and-fees.md), [ADR-004](ADR-004-factory-and-registry-for-provider-creation.md), [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md), [ADR-006](ADR-006-decorators-for-timeout-and-metrics.md), [ADR-009](ADR-009-builder-for-immutable-requests.md), [ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md).

## Context

### Business context

PayPlay's value is the orchestration: validate, claim the idempotency key, guard the order, route, charge, record the outcome, announce it. Vendors are the part that changes: a new provider next quarter (ZenPay is the "new provider" of scenario S05-01), a vendor that renames its status strings, one that is replaced. If the orchestration imports `CardCoClient`, every vendor change is a change to the code that moves money. The coupled baseline (ADR-015) shows the cost: its `pay` method names three vendors, their response codes and their exceptions inline.

### Functional requirements

- The core orchestration (`PaymentService`, `WebhookProcessor`, `Reconciler`, `Transitions`, `PaymentStore`) must be compilable and testable without any vendor class on the class path.
- The web layer must be able to drive either engine (refactored or legacy) through one seam, with identical JSON shapes.
- Adding a provider must add classes and change no line of the core (S05-01 asserts `core_provider_mentions` 0 and `core_vendor_imports` 0 through `changecost`).

### Non-functional requirements

- The rule must be enforced by a test, not by a wiki page: a rule that can be broken silently is a wish.
- No extra library: ArchUnit is not in the pom (brief section 1), so the test reads source text with `java.nio`.
- The ports must be small enough that a fake can implement them in a test in a few lines (Interface Segregation).

### Constraints

- Single Maven module (ADR-001): package boundaries are the only boundary, the compiler does not stop an illegal import, so the test must.
- Spring wiring must not leak into the core: `PaymentService` has a plain constructor and no annotations.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Ports in `port`, one `PaymentFacade` seam, wiring in `config.ServiceBeans`, rules enforced by a plain JUnit source scan `ArchitectureRulesTest` (chosen) | Yes | Cheap, no dependency, readable rules, fails the build on a violation. A text scan is weaker than bytecode analysis (see Negative). |
| B. Same structure, rules enforced by ArchUnit | Yes | The standard tool: bytecode based, catches reflection-free references precisely and supports layered rules. Adds a dependency and a learning curve to a week about the principle. A strong alternative for a real team. |
| C. Separate Maven modules (`core`, `providers`, `web`) | Yes | The compiler enforces the direction: a core module that does not list the providers module cannot import it. Week 04 shows the multi-module cost (build scripts, module plumbing). Considered for Week 06 (architecture styles). |
| D. Java Platform Module System (`module-info.java`) | Yes | Strongest encapsulation; awkward with Spring Boot's reflection and the test setup; not worth it here. |
| E. Convention only (code review, README) | Yes | Zero cost and no protection: the first hurried change adds an import. |
| F. Core depends on the vendor classes directly, adapters not needed | Yes | Fewest classes. This is the legacy engine, kept to show what it costs (ADR-015). |

Selection criteria, in order: (1) a violation fails a test, (2) the core is testable with fakes, (3) no new dependency, (4) the rule set is small and readable, (5) both engines share one seam.

## Decision

Option A. Dependency Inversion is applied at four seams and then locked by a test.

- Ports: [ChargePort](../../src/main/java/com/senior/payplay/port/ChargePort.java), [RefundPort](../../src/main/java/com/senior/payplay/port/RefundPort.java), [StatusPort](../../src/main/java/com/senior/payplay/port/StatusPort.java) (one method each) and `PaymentProvider extends ChargePort, RefundPort, StatusPort` with `name()` and `capabilities()`. The answer type `ProviderResult` has five outcomes (APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN) and `ProviderCodes` holds the code and message constants, so no vendor vocabulary crosses the port (Protected Variations). `port` imports only `domain` and `provider.fee` (the `FeePolicy` inside `ProviderCapabilities`).
- Facade seam: [PaymentFacade](../../src/main/java/com/senior/payplay/core/PaymentFacade.java) is the only thing the web layer holds (`pay`, `get`, `forOrder`, `events`, `refund`, `webhook`, `reconcile`, `providers`, `reset`). `PaymentService` (refactored) and `LegacyPaymentProcessor` (baseline) both implement it.
- Webhook seam: [WebhookEmitter](../../src/main/java/com/senior/payplay/provider/WebhookEmitter.java) is the interface the asynchronous UPI simulator calls; `config.InProcessWebhookEmitter` implements it and resolves the facade and the signer lazily through `ObjectProvider`, which breaks the cycle `VendorSimulators -> emitter -> facade -> registry -> blueprints -> VendorSimulators` (check C-17).
- Composition root: [ServiceBeans](../../src/main/java/com/senior/payplay/config/ServiceBeans.java) is the only place that constructs `PaymentService`, `LegacyPaymentProcessor`, `ProviderFactory` and `SwitchableRouting`. It chooses the engine by `payplay.engine` and is the only production class that imports both `core` and `legacy`. The lab controller reaches the vendor simulators through `config.LabVendors`, so `api` itself never imports `provider.vendor`.
- The executable rule set, [ArchitectureRulesTest](../../src/test/java/com/senior/payplay/ArchitectureRulesTest.java) (plain JUnit, no ArchUnit). It walks `src/main/java/com/senior/payplay`, extracts references with the regular expression `com\.senior\.payplay\.<package>\.<Class or *>` from every non-comment line (an `import` and a fully qualified name in code both count), and asserts:
  1. `domain` and `domain.state` refer to nothing but each other (`domainAndDomainStateImportNothingFromOtherProjectPackages`);
  2. `core` and its sub-packages never refer to `provider.vendor`, `legacy`, `api`, `config` or `lab` (`coreDoesNotKnowVendorsLegacyTheWebLayerConfigurationOrTheLab`);
  3. `port` refers only to `port`, `domain` and `provider.fee` (`portImportsOnlyDomainAndTheFeePolicies`);
  4. `provider.vendor` never refers to `core`, `api` or `legacy` (`vendorSimulatorsKnowNeitherCoreNorTheWebLayerNorLegacy`);
  5. `api` never refers to `provider.vendor` or `legacy` (`theWebLayerDoesNotReachIntoVendorsOrLegacy`);
  6. a guard test proves the rules cannot pass vacuously: at least 30 source files, at least one file in each of eight checked packages, and at least one recognised reference (`theSourceTreeIsPresentAndEveryCheckedPackageHasFiles`);
  7. a self-test of the extractor on a fixed text: imports, a static import, a wildcard import and a fully qualified `new com.senior.payplay.lab.Cli()` are found, a Javadoc mention, a block comment and a line comment are skipped (`theReferenceExtractorSeesImportsAndQualifiedNamesAndSkipsComments`).
- The second proof of the same principle is the test fixtures: `core/FakeProvider` implements `PaymentProvider` and `core/FakeRouting` implements `RoutingStrategy` in the test tree, and no file under `src/test/java/.../core` mentions `provider.vendor`. The whole core suite (idempotency, order guard, failover, reconciliation, webhooks, refunds) therefore runs against a scripted fake.
- Worked examples:
  1. Add ZenPay. Add `ZenPayBlueprint`, `ZenPayAdapter` and the vendor classes, list `zenpay` in `payplay.providers.enabled`: `PaymentService` is unchanged. `ExtensibilityTest.aPaymentIsRoutedThroughSwitchableRoutingToTheNewProviderWithoutChangingTheCore` does the same with a test-only blueprint.
  2. A violation. A developer adds `import com.senior.payplay.provider.vendor.CardCoClient;` to `PaymentService` to read a vendor field "just this once". `coreDoesNotKnowVendors...` fails with a message such as `core/PaymentService.java:NN refers to provider.vendor`; the same line written as a fully qualified name instead of an import fails identically.
  3. Swap the engine. `payplay.engine=legacy` (lab mode only, refused otherwise by `StartupChecks`) makes `ServiceBeans.paymentFacade` return `LegacyPaymentProcessor`; every controller keeps working because it holds a `PaymentFacade`.

## Rejected alternatives and reasons

- B (ArchUnit): technically better, rejected for dependency weight and because the point of the week is that the rule is visible in 200 lines of plain Java; a team with an existing ArchUnit setup should prefer it.
- C (modules): the strongest enforcement; deferred because Week 04 already carried the multi-module cost and Week 06 is the architecture-style week. The ports are the unit that would become a module boundary.
- D, E: too heavy or too weak, as in the table.
- F: the legacy engine is Option F on purpose.

## Consequences

### Positive

- The change cost of a new provider is additive: S05-01 predicts `core_provider_mentions` 0 and `core_vendor_imports` 0 after adding ZenPay, while the legacy column shows provider mentions throughout (S05-06; numbers are measured by the scenario, none are claimed here).
- Core tests run without a Spring context, a clock source, a vendor or a thread pool other than the fake's.
- The principle is checked on every `mvn test`, not once in a review.

### Negative

- The dependency inversion is partial. `core` still imports the concrete `provider.ProviderRegistry` and the `provider.routing` types (`RoutingStrategy`, `RoutingRequest`), because the rule forbids only `provider.vendor`, `legacy`, `api`, `config` and `lab`. `port` imports `provider.fee` (so a port depends on a package in the provider tree). A purist would move `FeePolicy` into `port` and put a `ProviderCatalog` interface in front of the registry.
- Packages `provider` and `provider.vendor` form a cycle that the test allows (17 section 8 item 25): the blueprints construct vendor clients, and the simulators know the `WebhookEmitter` interface that lives in `provider`.
- The test is a text scan: it does not see reflection or class names inside strings (`Class.forName("...")`), nor a vendor object that is reached through a method chain without ever naming its type. It protects the direction of imports and qualified names, not behaviour.
- The `api` package imports `config` (`ServiceStats`, `PayPlayProperties`, `LabVendors`, `LabResetService`, `PatternCatalog`), which no rule forbids; `config` is the composition root and therefore knows everything, so `api -> config` is a pragmatic hole rather than an inversion.
- A text scan checks `src/main/java` relative to the working directory; run from another directory it fails the guard test instead of passing silently, which is the safe failure.
- More types than a small gateway needs (ports, facade, emitter interface, composition root): ADR-010 trades readability of small code for the ability to explain the principle (17 section 8 item 13).

## Risks and failure modes

- Someone relaxes a rule to make a build pass: the rule set is five short predicates in one test file; the review catches a changed predicate far more easily than a deleted wiki sentence. The "present and non-vacuous" guard protects against moving the source root without updating the path.
- Comment-only references are skipped by design; a vendor class named in a Javadoc passes. That is intended (documentation may name a vendor) and is why `changecost` (ADR-015) counts words rather than imports.
- A new package (for example `security`) is not covered until a rule is added: the rules enumerate packages, they do not default to deny.
- Spring wiring errors (a missing bean for `PaymentFacade`) appear at start-up, not in this test; `StartupChecksTest.validConfigurationsStartAndTheEngineSwitchPicksTheRightFacade` covers the switch.

## Operational burden

None at run time. At build time one more test class that reads the 154 main source files (count of this generation); its runtime is not measured here (ESTIMATE: well under a second, UNVERIFIED).

## Reversibility

MEDIUM-HIGH. The rules can be replaced by ArchUnit or by modules without changing production code, because the ports and the facade already exist. Collapsing the ports would be a larger refactor and would give up testability with fakes.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `ArchitectureRulesTest` (the seven methods above), `ExtensibilityTest` (`aTestOnlyBlueprintIsDiscoveredAndBuiltByTheUnchangedFactory`, `aPaymentIsRoutedThroughSwitchableRoutingToTheNewProviderWithoutChangingTheCore`), the core suite with `FakeProvider` and `FakeRouting` (for example `FailoverTest`, `OrderGuardTest`, `IdempotencyTest`), `ProviderContractTest` (14 contract tests that every adapter must pass, which is what makes adapters substitutable: Liskov), `StartupChecksTest.validConfigurationsStartAndTheEngineSwitchPicksTheRightFacade`, `PatternCatalogTest` (the group "Dependency Inversion" lists `port.ChargePort`, `port.RefundPort`, `port.StatusPort`, `port.PaymentProvider`, `core.PaymentFacade`, `provider.WebhookEmitter`).
- Scenarios: S05-01 (add a provider; `changecost` core columns), S05-06 (coupled baseline versus refactor columns), S05-11 (`GET /lab/patterns` plus `bash scripts/test.sh --class ArchitectureRulesTest` giving `failures=0 errors=0`; UNVERIFIED until run).
- Checks: C-16 (`changecost` scan paths and token counting), C-17 (engine switching and the lazy emitter without a bean cycle), C-20 (pattern reflection inside the fat jar).

## Migration trigger

Reconsider if: a second team or a second deployable consumes `port` (promote it to a module and let the compiler enforce the direction); a rule is violated twice in review (switch to ArchUnit); `core` needs a second routing source (put an interface in front of `ProviderRegistry`); a security or persistence package appears (add rules for it first).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (principles: SOLID, GRASP; dependency inversion at architecture scale in a later week), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (in-process structure: layered, clean, hexagonal or onion)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Known limitations: [17 section 8 item 13](../17-VERIFICATION.md), [item 25](../17-VERIFICATION.md)
