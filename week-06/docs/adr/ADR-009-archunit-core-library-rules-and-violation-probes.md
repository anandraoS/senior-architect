# ADR-009: ArchUnit core library called from plain JUnit, rules as shared factories, and a violation probe for every rule

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests (counted by reading the files, PREDICTED to pass, none run): `ArchitectureTest` layered 7, clean 10, hexagonal 11, onion 5 (33); `ArchitectureViolationProbeTest` layered 5, clean 15, hexagonal 15, onion 6 (41). ArchUnit 1.4.1 and every API name used here are UNVERIFIED (check C-02); "every rule passes and every probe fails as intended" is check C-13. Limits: 17 section 8 items 7, 14 and 17 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md), [ADR-016](ADR-016-choosing-an-architecture-decision-framework.md).

## Context

### Business context

An architecture drawn on a slide erodes the first time somebody imports the wrong class under deadline. The whole week compares four styles by what their dependency arrows allow; a claim such as "the inner ring of clean has no Spring" is worth something only if a build fails when it stops being true. ArchUnit is the usual tool for this (it is a fitness function in the sense of evolutionary architecture: an executable check of an architectural characteristic). Week 05 enforced its one rule set by scanning source text (Week 05 ADR-010, no ArchUnit). Week 06 is the architecture-style week, so it uses the bytecode-based tool and teaches its sharp edges.

### Functional requirements

- Every variant has executable rules for its own style (layered: downward dependencies; clean: inward rings; hexagonal: ports and adapters; onion: concentric rings) and a rule that its inner rings contain no `org.springframework`, `jakarta` or `java.sql` dependency (layered: only its `model`).
- Every rule has at least one violation probe: a deliberately violating, test-only class under a `probe` package, and a test that requires the rule to FAIL on it. A rule that never fails would be decoration.
- Probe classes must never be seen by the production rules.
- The rules must run offline, without a Spring context and without a database (scenario S06-08 runs them per variant with `test.sh`, which removes any ambient `PB_DB_PASSWORD`).

### Non-functional requirements

- One test method per rule, so that a failure names the rule and the declared count equals the rule count.
- One test-scope dependency, identical in the four independent poms (ADR-001): `com.tngtech.archunit:archunit:1.4.1`.
- Rules written once per variant and evaluated against two class sets (production, probe).

### Constraints

- ArchUnit checks static class-file dependencies only: reflection, wiring by name, SQL text and runtime proxies are invisible (17 section 8 item 7).
- The brief fixes the core library (`archunit`), not `archunit-junit5` (brief section 1).
- Java 21 class files and the JUnit version that Spring Boot 4 manages are UNVERIFIED (C-01, C-02).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. ArchUnit core library, rules as static factories in `ArchitectureRules`, JUnit methods call `rule.check(classes)` (chosen) | Yes | The rule is an ordinary value (`ArchRule`), so the same object runs against production classes (must pass) and against a probe (must throw). No second test engine. |
| B. `archunit-junit5` with `@AnalyzeClasses` and `@ArchTest` | Yes | The idiomatic route and fine for a team that only wants "rules pass". The engine binds a rule to one class set through an annotation, so a "must fail on this other class set" probe still needs the core API (`rule.check` inside `assertThrows`), and a second JUnit engine must match the Jupiter version managed by Boot 4 (UNVERIFIED). Two mechanisms for one job. |
| C. Plain-text scan of `src/main/java` (Week 05 style) | Yes | No dependency, but it sees import lines and qualified names, not class-file dependencies (field types, supertypes, annotations, generics); no `layeredArchitecture`/`onionArchitecture` vocabulary. Weaker for the style week. |
| D. Maven modules (one module per ring) or JPMS | Yes | The compiler enforces direction. Deferred: the four variants are deliberately single-module (ADR-001) and module boundaries are Week 07's subject. |
| E. Spring Modulith style verification | Yes | Verifies module boundaries of a modular monolith; a different granularity than rings inside one module (Week 07). |
| F. Convention and code review only | Yes | Zero cost, no protection. |

Selection criteria, in order: (1) a violation fails a test, (2) the rule can be shown to fail (probe), (3) one dependency, no second engine, (4) one test method per rule, (5) the rule reads like the style's own vocabulary.

## Decision

Option A. Each variant has three files in its test tree (paths are relative to `variants/<name>/src/test/java/com/senior/pocketbank/`; hexagonal keeps them in the package `architecture`):

- `ArchitectureRules` (a final helper, not a test): static methods returning `ArchRule` built with `ArchRuleDefinition`, `Architectures.layeredArchitecture()` / `onionArchitecture()` and `SlicesRuleDefinition.slices()`; every rule has `.as(...)` and `.because(...)`.
- `ArchitectureTest`: imports the PRODUCTION classes once (`new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages("com.senior.pocketbank")`) and has one method per rule calling `.check(production)`.
- `ArchitectureViolationProbeTest`: runs ONE rule against ONE probe import and expects an `AssertionError`.

Why the core library from plain JUnit and not `archunit-junit5`: (1) the rule must be reusable as a value for the probe test; (2) the test code stays an ordinary Jupiter test class, visible to `-Dtest=ArchitectureTest` and `-Dtest=ArchitectureViolationProbeTest` exactly as scenario S06-08 runs them; (3) no extra engine to keep compatible with the Jupiter version of Boot 4; (4) the import (`ClassFileImporter`, `ImportOption`) is explicit in the test, which is where the probe tests differ per variant.

### Rules per variant

| Variant | Rules (ids as in the source) | Declared `ArchitectureTest` methods |
|---|---|---|
| layered | layered architecture web, service, repository, model, config with optional layers; `web` must not depend on `repository`; `repository` and `model` must not depend on `web`; the layer packages are free of cycles (`slices().matching("com.senior.pocketbank.(*)..")`); `model` must not depend on `org.springframework`. Nothing forbids `service` from using Spring or the concrete repositories: that absence is the finding (ADR-003) | 7 = 2 guards + 5 rules |
| clean | R1 entity only on `java..` and itself; R2 usecase only on entity, usecase, `java..`; R3 adapters only inward or on named libraries; R4a..R4d web and the two persistence adapters independent of each other; R5 nothing outside `framework` and the root depends on `framework`; R6 no spring, jakarta, `java.sql`, `javax.sql` in entity and usecase. No cycle rule | 10 = 1 guard + 9 rules |
| hexagonal | R1 domain only on `java..`; R2 application only on domain and `java..`; R3 no spring, jakarta, sql in the core; R4 `adapter.in` never on `port.out`, `application.service`, `adapter.out`, `bootstrap`; R5 `adapter.out` only on port.out, domain and libraries; R6a/R6b jdbc and memory independent; R7 fault adapter independent; R8 persistence adapters independent of fault, web, bootstrap; R9 only bootstrap and the root depend on `bootstrap`; R10 no cycles between top-level packages | 11 rules, no guard method |
| onion | `onionArchitecture()` with domain models `..core.model..`, domain services `..core.repository..` and `..core.service..`, application services `..application..`, adapters web, jdbc, memory, config; no framework or `java.sql` in `core` and `application`; `core.model` self-contained; no ring cycles | 5 = 4 rules + 1 population guard |

### Which probe breaks which rule, and the overlaps

A probe is a class that nobody instantiates; the test imports it and checks the rule throws. Several rules overlap by design or by accident; the table lists them (the "also" column is my reading of the rules, not asserted by a test, UNVERIFIED).

| Variant | Probe (test-only class) | Rule it targets | Also violates (by reading) | Note |
|---|---|---|---|---|
| layered | `ServiceUsesWebProbe` (+ `ApiError` imported) | layered architecture | | accessed-side rule: needs both ends |
| layered | `WebUsesRepositoryProbe` | web not on repository | layered architecture, if `AccountRepository` were imported | |
| layered | `RepositoryUsesWebProbe` | repository and model not on web | layered architecture, if `ApiError` were imported | |
| layered | `CycleServiceProbe` + `CycleRepositoryProbe` | cycle rule | layered architecture (a repository class using service) | both ends imported |
| layered | `ModelUsesSpringProbe` | model not on spring | | |
| clean | `EntityDependsOnUsecaseProbe` | R1 | | |
| clean | `EntityUsesJakartaProbe` | R1 and R6 (both asserted) | | two tests, one probe |
| clean | `UsecaseDependsOnAdapterProbe` | R2 | | |
| clean | `UsecaseUsesSpringProbe` | R2 and R6 (both asserted) | | two tests, one probe |
| clean | `UsecaseUsesJavaSqlProbe` | R6 | R2 does NOT report it (`java.sql` is under `java..`): `r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt` asserts exactly that | the reason R6 exists |
| clean | `WebDependsOnApplicationProbe` | R3 | | targets the root `PocketBankApplication` |
| clean | `WebUsesFrameworkProbe` | R5 | R3 (the allowed list has no `framework`) | |
| clean | `WebDependsOnPersistenceProbe`, `PersistenceDependsOnWebProbe`, `JdbcDependsOnMemoryProbe`, `MemoryDependsOnJdbcProbe` | R4a, R4b, R4c, R4d | | one probe each |
| hexagonal | `DomainUsesApplication` | R1 | | |
| hexagonal | `DomainUsesSql` | R3 | R1 does NOT report it (`java.sql` is under `java..`) | same reason as clean R6 |
| hexagonal | `ApplicationUsesAdapter` | R2 | | |
| hexagonal | `ApplicationUsesSpring` | R3 | R2 | asserted for R3 only |
| hexagonal | `WebUsesOutputPort`, `WebUsesService`, `WebUsesPersistenceAdapter` | R4 | | the four web probes share one package, so R4 reports all four; each test requires its OWN class name in the report |
| hexagonal | `WebUsesBootstrap` | R9 (and R4) | R4 | test asserts R4 |
| hexagonal | `JdbcUsesService` | R5 | | |
| hexagonal | `JdbcUsesMemory`, `MemoryUsesJdbc` | R6a, R6b | | |
| hexagonal | `FaultUsesPersistence` | R7 | | |
| hexagonal | `PersistenceUsesFault` | R8 | | |
| hexagonal | `FaultUsesBootstrap` | R9 (and R7) | R7, R5 | test asserts R9 |
| hexagonal | `CycleDomainSide` + `CycleApplicationSide` | R10 | R1 (domain probe uses application) | both packages imported; the test does not check a class name |
| onion | `ModelUsesServiceProbe` | onion rings and `core.model` self-contained (both asserted) | | two tests, one probe |
| onion | `ServiceUsesApplicationProbe` | onion rings | | |
| onion | `ApplicationUsesInfrastructureProbe` | onion rings | | shares the package `application.probe` with the next row |
| onion | `ApplicationUsesJdbcApiProbe` | framework-free inner rings | the onion rule does not report `java.sql` (it is in no layer) | because both application probes share a package and the tests only look for the package name in the report, a sibling's violation would satisfy the assertion; by my reading each rule reports only its own probe |
| onion | `RepositoryUsesSpringProbe` | framework-free inner rings | | |

Gaps by design or oversight: clean has no cycle rule; the onion cycle rule `noRingCycles` has NO probe (its test is the only evidence it can fail: a gap, reported); the layered rule set does not forbid `service -> Spring`.

## The two import disciplines (known defect 17)

Rules judge either the ACCESSING side or the ACCESSED side, and that decides what a probe must import.

- Accessing-side rules (`noClasses().that().resideInAPackage(X).should().dependOnClassesThat()...`, `classes().that()...should().onlyDependOnClassesThat()...`): the selection is the imported classes in X and the targets are matched by NAME. Importing only the violating class is enough; the target need not be on the import. Clean and hexagonal probe tests import only probe packages; the hexagonal header says so.
- Accessed-side rules (`layeredArchitecture()` with `mayOnlyBeAccessedByLayers`, and `onionArchitecture()`, which is built on it): ArchUnit evaluates a layer by looking at who accesses its members, so the accessed class must be among the imported classes or there is nothing to report. The layered probe therefore imports `ServiceUsesWebProbe` and the production class `ApiError` class by class (`classes(ServiceUsesWebProbe.class, ApiError.class)`); the onion probe test imports ALL production classes plus ONE probe package, through a custom `ImportOption` that keeps everything outside `/test-classes/` and only the probe folder inside it (the earlier version imported probes alone and could not fail; fixed in the review round, 17 section 8 item 24).
- Slice rules (cycles) need both ends: the layered and hexagonal cycle probes import both probe classes or packages.

Whether the same distinction holds in ArchUnit 1.4.1 exactly as described is UNVERIFIED (C-02): it is the reading that the source comments and the ArchUnit documentation I know support, and the probe tests are the check.

## The non-empty selection guard

A rule whose `that()` selects nothing proves nothing. Three defences exist and they are not equal:

1. ArchUnit's own default (a `should()` over an empty selection fails, property `archRule.failOnEmptyShould`, true by default in 1.x): UNVERIFIED for 1.4.1; hexagonal leans on it.
2. A guard test in `ArchitectureTest`: layered `guardProductionClassesAreImported` and `guardProbeClassesAreNotInTheProductionImport`; clean `somethingWasImported` (more than 50 production classes); onion `everyRingOfTheProductionCodeIsPopulated` (needed because the onion rule runs with `withOptionalLayers(true)`; the layered rule uses `optionalLayer` for the same reason: so that the very same rule can run on a probe that holds only some layers); hexagonal has none.
3. The probe test: layered requires `Probe` in the report, hexagonal requires the exact probe class name, onion requires the probe package name; clean only calls `assertThrows`, so a rule that failed for an empty selection would pass its probe test (the weakest of the four, reported).

## Rejected alternatives and reasons

- B (`archunit-junit5`): good for rules-only suites; rejected because the probe needs the core API anyway and a second engine is a compatibility risk (UNVERIFIED) for no gain here.
- C (text scan): Week 05's choice; it cannot see field types and supertypes and has no style vocabulary.
- D and E (modules, Modulith): different granularity (Week 07); would also give up the single-module comparison.
- F (convention): the lab exists to show that conventions erode.

## Consequences

### Positive

- Every claim of the comparison ("the inner ring has no Spring") is backed by a rule and, for each rule except one, by a probe that shows the rule can fail.
- The rules are short, named, and carry a `because(...)` sentence that appears in the failure report.
- No second test engine; plain `mvn test -Dtest=ArchitectureTest` works per variant, offline.

### Negative

- Static analysis only (17 section 8 item 7): `@ConditionalOnProperty` wiring, a bean looked up by name, SQL text and proxies are invisible. The onion `AppConfig` sees only interfaces because the persistence adapters register themselves with `@ConditionalOnProperty` (see the Javadoc of the onion `ArchitectureRules`): a convention the rule cannot check.
- Rules are hand-written per variant: four rule sets, four vocabularies, no shared base; a comparison of "rule counts" (5, 9, 11, 4) measures how the author split the rules, not how strict the style is.
- Optional layers and probes that import production classes make the probe tests depend on the production class set; a renamed production class breaks a probe (`ApiError`, `PocketBankApplication`, `MemoryStore`, `JdbcAccountAdapter`).
- The failure message wording and the probe assertion on it ("Probe", the class name, the package name) are UNVERIFIED (C-02).

## Risks and failure modes

- A rule is relaxed to make a build pass: the rule is a few lines in one file and carries a `because`; review catches a changed predicate more easily than a wiki edit. The guards protect against a moved source root.
- A new package (for example `security`) is covered by no rule until one is added: the rules enumerate packages, they do not default to deny.
- A rule passes for the wrong reason (empty selection, or a probe that fails for an unrelated reason): see the three defences above; clean is the weakest.
- ArchUnit 1.4.1 cannot read Java 21 class files or an API name differs (`onionArchitecture().withOptionalLayers`, `consideringAllDependencies`, `SlicesRuleDefinition`): the whole `Architecture*Test` family errors at class load, which scenario S06-08 reports as errors, not failures (C-02).
- The onion probe filter relies on the string `/test-classes/` in the class-file location; a different build layout (or a Windows path form) would import no probe and the probe tests would fail loudly rather than pass (UNVERIFIED).

## Operational burden

None at run time. At build time each `ArchitectureTest` imports the production classes once (`@BeforeAll`) and each probe test imports a handful of classes per method; none starts Spring or a database. Runtime is not measured here (ESTIMATE: a few seconds per variant, UNVERIFIED).

## Reversibility

HIGH. The rules live in four helper files and use only ArchUnit's public API. Moving `ArchitectureTest` to `archunit-junit5` is mechanical (the same factories become `@ArchTest` fields); the probe tests would keep the core API. Dropping ArchUnit would mean replacing the rules by a text scan like Week 05 and losing the style vocabulary.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `ArchitectureTest` in each variant (methods listed in the table above; for example layered `layersDependDownwardOnly`, clean `somethingWasImported`, hexagonal `r10NoCyclesBetweenTopLevelPackages`, onion `everyRingOfTheProductionCodeIsPopulated`) and `ArchitectureViolationProbeTest` (for example layered `layeredRuleFailsWhenServiceUsesWeb`, clean `r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt`, hexagonal `r4WebToBootstrapIsReported`, onion `onionRuleReportsTheApplicationUsingAnAdapter`).
- Scenarios: S06-08 (runs both classes per variant and requires green, not skipped, not empty; asserts conservative minima of 4 and 3 tests, not the exact counts above), S06-09 (inner-ring Spring import count through the Compare tool, the same fact seen by text).
- Checks: C-02 (API names, Java 21 class files, empty-selection behaviour), C-13 (every rule passes and every probe fails as intended), C-19 (the counts above).

## Migration trigger

Reconsider if: a second deployable or team consumes an inner ring (promote the ring to a Maven module and let the compiler enforce direction, Week 07); a rule is relaxed twice in review (add a ratchet or switch to `archunit-junit5` with frozen violations); the number of probes becomes a maintenance cost (generate probes from the rule list); a rule must see wiring by name (add a Spring context test).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (architecture styles), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-13 in-process structure)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../10-TESTING.md](../10-TESTING.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Source: [layered rules](../../variants/layered/src/test/java/com/senior/pocketbank/ArchitectureRules.java), [clean rules](../../variants/clean/src/test/java/com/senior/pocketbank/ArchitectureRules.java), [hexagonal rules](../../variants/hexagonal/src/test/java/com/senior/pocketbank/architecture/ArchitectureRules.java), [onion rules](../../variants/onion/src/test/java/com/senior/pocketbank/ArchitectureRules.java), [onion probe test](../../variants/onion/src/test/java/com/senior/pocketbank/ArchitectureViolationProbeTest.java), [scenario S06-08](../../scenarios/S06-08.sh)
- Known limitations: [17 section 8 item 7](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md)
