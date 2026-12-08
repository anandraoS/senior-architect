# ADR-002: Module boundaries checked with ArchUnit rules and violation probes, not with Spring Modulith

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. Declared test methods (counted by reading the files, PREDICTED to pass, none run): `ModuleBoundaryTest` 27 (6 guards plus 21 rules), `ModuleBoundaryViolationProbeTest` 13 (1 control, 1 isolation test, 11 probe assertions). ArchUnit 1.4.1 and every API name used here are UNVERIFIED (check C-02). Spring Modulith 2.x for Spring Boot 4 was not available to check (known defect 9). Verify on the Mac.
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md), [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md), [ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md), [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [ADR-014](ADR-014-coupling-tool-metrics-and-their-limits.md).

## Context

A module boundary that is only a naming convention erodes the first time somebody imports the wrong class under deadline. The modular app declares a module map (ordering may use catalog and inventory; every other module may use only the shared kernel; the platform may use every module API; no module may use the platform) and a privacy rule (nobody outside module `m` may use `m.internal..`). The week is worth something only if a build fails when that stops being true, and if the rules can be shown to fail on a violation (a rule that never fails is decoration, Week 06 [ADR-009](../../../week-06/docs/adr/ADR-009-archunit-core-library-rules-and-violation-probes.md)).

The master prompt says "Spring Modulith where compatible". Modulith is the natural tool for a Spring modular monolith. It could not be used with confidence here.

### Functional requirements

- Executable rules for: private internals (MR1), no cycles between top-level slices (MR2), only declared module edges (MR3), a framework-free shared kernel (MR4), API packages that do not mention their own internals (MR5), the JDK HTTP client in exactly one adapter (MR6), modules that do not know the platform (MR7), controllers in web packages (MR8).
- One probe class per rule family that violates it on purpose, in `src/test/java`, invisible to the production import.
- Rules run offline, in plain JUnit, with no Spring context and no port (check C-17 style).

### Non-functional requirements

- One test method per rule, so a failure names the rule; each rule has `.as(...)` and `.because(...)`.
- One test-scope dependency: `com.tngtech.archunit:archunit:1.4.1` (the core library, not `archunit-junit5`), pinned in `apps/modular/pom.xml`.
- A guard for every rule group so that an empty selection cannot pass silently.

### Constraints

- Spring Boot 4.0.0 itself is UNVERIFIED (C-01). Modulith 2.x for Boot 4 is UNVERIFIED and not present locally (known defect 9). No new unverified framework dependency is added when the same checks can be written with a library that is already in the build.
- ArchUnit sees static class-file dependencies only (known defect 6) and judges only the classes it imported (known defect 7).

## Decision

Write the module rules as ArchUnit rules, in one helper class, called from plain JUnit. Keep the Modulith mapping as documentation (below), not as code.

The files (all under `apps/modular/src/test/java/com/senior/ordertown/architecture/` except the probes):

- `ArchitectureRules`: a final helper with 21 static rule factories and `allRules()`. `productionClasses()` imports `com.senior.ordertown` with `ImportOption.DoNotIncludeTests`.
- `ModuleBoundaryTest`: imports the production classes once and has one test per rule (27 tests = 6 guards + 21 rules).
- `ModuleBoundaryViolationProbeTest`: runs ONE rule against ALL production classes PLUS ONE probe class, and requires an `AssertionError` that names the probe.
- Seven probe classes, in `probe` subpackages of the test tree.

### The 21 rule factories

| Rule | Factories (count) | What it forbids |
|---|---|---|
| MR1 | `mr1CatalogInternalIsPrivate`, `mr1OrderingInternalIsPrivate`, `mr1InventoryInternalIsPrivate`, `mr1BillingInternalIsPrivate`, `mr1FulfilmentInternalIsPrivate` (5) | A class outside module `m` using `m.internal..` |
| MR2 | `mr2TopLevelSlicesAreFreeOfCycles` (1) | A dependency cycle between the slices `catalog`, `ordering`, `inventory`, `billing`, `fulfilment`, `shared`, `platform` (`slices().matching("com.senior.ordertown.(*)..")`) |
| MR3 | `mr3CatalogDependsOnSharedOnly`, `mr3InventoryDependsOnSharedOnly`, `mr3BillingDependsOnSharedOnly`, `mr3FulfilmentDependsOnSharedOnly`, `mr3OrderingDependsOnCatalogInventoryAndSharedOnly`, `mr3SharedKernelDependsOnNoModule` (6) | Any module dependency not on the map; ordering may use catalog and inventory, nobody may use the platform |
| MR4 | `mr4SharedKernelIsFrameworkFree` (1) | `org.springframework..`, `tools.jackson..`, `jakarta..` in `shared..` outside `shared.web..` |
| MR5 | `mr5CatalogApiDoesNotDependOnItsInternal`, `mr5OrderingApi...`, `mr5InventoryApi...`, `mr5BillingApi...`, `mr5FulfilmentApi...` (5) | A class of module `m` outside `m.internal..` depending on `m.internal..` |
| MR6 | `mr6HttpClientOnlyInTheRemoteAdapter` (1) | `java.net.http..` outside `fulfilment.internal.remote..` |
| MR7 | `mr7ModulesDoNotDependOnThePlatform` (1) | A module depending on `platform..` |
| MR8 | `mr8RestControllersLiveInWebPackages` (1) | A `@RestController` outside `..internal.web..` or `..platform.web..` |

Total 5 + 1 + 6 + 1 + 5 + 1 + 1 + 1 = 21.

### The seven probes and what each one proves

| Probe class (test-only) | Rules asserted in `ModuleBoundaryViolationProbeTest` | Note |
|---|---|---|
| `billing.internal.probe.BillingTouchesOrderingInternal` | MR1 (ordering), MR3 (billing) | Holds an `InMemoryOrderStore` field |
| `catalog.probe.CatalogDependsOnOrdering` | MR2, MR3 (catalog); `mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi` asserts MR1 does NOT report it | Uses only `OrderingApi`; closes a cycle with the real `ordering` to `catalog` edge, which is why production classes must be in the import |
| `shared.probe.SharedKernelUsesSpring` | MR4 | Calls Spring's `StringUtils` |
| `ordering.probe.OrderingApiLeaksInternal` | MR5 (ordering) | Public method returns `InMemoryOrderStore` |
| `ordering.probe.OrderingUsesHttpClient` | MR6 | Calls `HttpClient.newHttpClient()` |
| `inventory.probe.InventoryDependsOnPlatform` | MR7, MR3 (inventory) | Holds `InProcessEventBus`; would also close a cycle (MR2, not asserted) |
| `fulfilment.probe.FulfilmentDependsOnBilling` | MR3 (fulfilment) | Uses only `BillingApi`, so MR1 stays satisfied |

### Why several rules and not one

MR1 does not forbid using another module's PUBLIC API, so a `catalog` class that calls `OrderingApi` passes MR1. It is caught by MR3 (the edge is not on the map) and MR2 (it closes a cycle). The probe test documents this on purpose.

### The import technique of the probe test

ArchUnit judges only what it imported. MR1 judges the ACCESSED side and MR2 compares slices, so the probe alone is not enough. The test imports all production classes with `DoNotIncludeTests`, converts them with `JavaClass.reflect()` to `Class` objects, adds the single probe, and re-imports the list with `importClasses(Class...)`. That keeps exactly one probe in each import (a package import without `DoNotIncludeTests` would also pull in every other probe). `controlEveryRulePassesOnTheProductionClassesWithoutAProbe` shows a failing probe test is a statement about the probe and not about a production defect; `probesAreTestOnlyAndAbsentFromTheProductionImport` shows the probes never reach the production import.

### The guards of `ModuleBoundaryTest`

`guardProductionImportIsNotEmptyAndHoldsNoProbe` (more than 25 classes, no `.probe.` class), `guardEveryModuleHasApiAndInternalClasses` (protects MR1, MR3, MR5), `guardEverySliceAndThePlatformExist` (MR2, MR7), `guardSharedKernelAndItsWebSupportBothExist` (MR3, MR4), `guardRestControllersExist` (MR8, at least 5 controllers), `guardRemoteAdapterExistsAndReallyUsesTheHttpClient` (MR6). Package patterns are fully qualified because ArchUnit also matches dependency targets by name: a loose `..web..` would match `org.springframework.web`.

### Mapping to Spring Modulith (documentation only, my reading, UNVERIFIED, verify on the Mac)

| Modulith idea (as I know it from its documentation) | This lab |
|---|---|
| A top-level package under the application package is a module; its subpackages are internal unless exposed | MR1 plus [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md): root package public, `internal` private |
| `@ApplicationModule(allowedDependencies = ...)` and `ApplicationModules.verify()` | MR3, one factory per module |
| Cycle detection between modules | MR2 |
| Module documentation and event publication registry (outbox, JDBC) | Not built; the bus and its limits are ADR-006, the outbox is the next step (known defect 3) |

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. ArchUnit core library, rules as factories, plain JUnit (chosen) | Yes | A rule is a value: the same object runs on production (must pass) and on production plus a probe (must throw). No second engine, no unverified framework dependency. |
| B. Spring Modulith verification | Yes in principle | Compact and idiomatic, with module documentation and an event registry. Rejected here because Modulith 2.x for Boot 4 is UNVERIFIED and not locally resolvable (known defect 9); a dependency that may not resolve would block the whole build and the lab. Right when the version pair is confirmed on the Mac and the team wants its event registry. |
| C. `archunit-junit5` with `@ArchTest` | Yes | Fine for a rules-only suite; a "must fail on this other class set" probe still needs the core API, and a second JUnit engine must match the Jupiter version of Boot 4 (UNVERIFIED). Two mechanisms for one job. |
| D. Maven submodules or JPMS | Yes | The compiler enforces direction. Heavier build, three independent builds are already a design constraint (ADR-001), and Spring component scanning across JPMS modules adds friction. Right when the boundary must be enforced against people who ignore tests. |
| E. Convention and review only | Yes | Zero cost, no protection; the lab exists to show erosion. |

Selection criteria, in order: (1) a violation fails a test, (2) the rule can be shown to fail (probe), (3) no new unverified dependency, (4) one test per rule, (5) the rule reads like the module vocabulary.

## Consequences

### Positive

- Every statement of the module map is backed by a rule and, for each rule family except MR8 (see gaps), by a probe that shows it can fail.
- Rules carry a `because(...)` sentence that appears in the failure report.
- Plain `mvn test -Dtest=ModuleBoundaryTest` works offline per app; scenario S07-05 runs both classes and requires green, not skipped, not empty.

### Negative

- Known defect 6: static class-file dependencies only. Reflection, wiring by bean name, event payloads by string and runtime proxies are invisible, and the event types in the shared kernel are an allowed dependency of everyone.
- Known defect 7: judged-side rules see only imported classes; behaviour of ArchUnit 1.4.1 on an empty selection is UNVERIFIED (C-02), hence the guards.
- Gaps by design or oversight (reported, not fixed): MR8 has no probe; the MR1 probe exists for `ordering` only (the four other MR1 factories share `internalIsPrivate(m)` but are not individually probed); the MR3 factories for `ordering` and the shared kernel and four of the five MR5 factories have no probe; the convention "API types carry no Spring annotation" (brief section 4.1) is NOT a rule (reading: no `org.springframework` import exists in the five root packages, but nothing enforces it).
- A renamed production class breaks a probe that names it (the probes name `InMemoryOrderStore`, `InProcessEventBus`).
- The text of ArchUnit violation messages and `JavaClass.reflect()` are UNVERIFIED (C-02); the probe assertion requires the probe's simple name in the message.

## Validation

All PREDICTED, none run.

- `ModuleBoundaryTest`: for example `mr1OrderingInternalIsPrivate`, `mr2TopLevelSlicesAreFreeOfCycles`, `mr3OrderingDependsOnCatalogInventoryAndSharedOnly`, `mr4SharedKernelIsFrameworkFree`, `guardRemoteAdapterExistsAndReallyUsesTheHttpClient`.
- `ModuleBoundaryViolationProbeTest`: `mr1FailsWhenBillingTouchesTheOrderingInternal`, `mr2FailsWhenCatalogDependsOnOrderingAndClosesACycle`, `mr4FailsWhenTheSharedKernelUsesSpring`, `mr5FailsWhenTheOrderingApiLeaksAnInternalType`, `mr6FailsWhenOrderingUsesTheHttpClient`, `mr7FailsWhenInventoryDependsOnThePlatform`, `mr3FailsWhenFulfilmentDependsOnBilling`.
- Scenario S07-05 (10 assertions: two classes times five, with documented ASSUMED minima of 8 and 7 tests, not the exact declared counts).
- Checks: C-02 (ArchUnit resolves, API names exist, Java 21 class files, empty selection behaviour), C-08 (every rule passes and every probe fails as intended), C-19 (counts 27 and 13).
- Manual experiment (documented in S07-05): add an import of `ordering.internal` to a billing class and run `ModuleBoundaryTest`; the expected result is a failing `mr1OrderingInternalIsPrivate`.

## Related known defects

17 section 8 items [6](../17-VERIFICATION.md), [7](../17-VERIFICATION.md), [9](../17-VERIFICATION.md), [3](../17-VERIFICATION.md) (all OPEN).

## Links

- Foundation: [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-14).
- Documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../10-TESTING.md](../10-TESTING.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [README.md](README.md).
- Week 06 predecessor: [Week 06 ADR-009](../../../week-06/docs/adr/ADR-009-archunit-core-library-rules-and-violation-probes.md).
- Source: [ArchitectureRules](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java), [ModuleBoundaryTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryTest.java), [ModuleBoundaryViolationProbeTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryViolationProbeTest.java), [BillingTouchesOrderingInternal](../../apps/modular/src/test/java/com/senior/ordertown/billing/internal/probe/BillingTouchesOrderingInternal.java), [CatalogDependsOnOrdering](../../apps/modular/src/test/java/com/senior/ordertown/catalog/probe/CatalogDependsOnOrdering.java), [SharedKernelUsesSpring](../../apps/modular/src/test/java/com/senior/ordertown/shared/probe/SharedKernelUsesSpring.java), [OrderingApiLeaksInternal](../../apps/modular/src/test/java/com/senior/ordertown/ordering/probe/OrderingApiLeaksInternal.java), [OrderingUsesHttpClient](../../apps/modular/src/test/java/com/senior/ordertown/ordering/probe/OrderingUsesHttpClient.java), [InventoryDependsOnPlatform](../../apps/modular/src/test/java/com/senior/ordertown/inventory/probe/InventoryDependsOnPlatform.java), [FulfilmentDependsOnBilling](../../apps/modular/src/test/java/com/senior/ordertown/fulfilment/probe/FulfilmentDependsOnBilling.java), [pom.xml](../../apps/modular/pom.xml), [scenario S07-05](../../scenarios/S07-05.sh).
