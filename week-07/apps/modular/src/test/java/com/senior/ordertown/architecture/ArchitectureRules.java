package com.senior.ordertown.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import java.util.List;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Test helper (not a test), role: the module-boundary rules MR1..MR8 of the OrderTown modular monolith as static
 * factories (brief 4.5). The same rule object runs against the production classes in {@code ModuleBoundaryTest} and
 * against production plus one deliberately violating probe class in {@code ModuleBoundaryViolationProbeTest}, which is
 * the proof that each rule CAN fail.
 *
 * <p>Vocabulary (brief 4.1). A module {@code m} is one of catalog, ordering, inventory, billing, fulfilment. Its ROOT
 * package {@code com.senior.ordertown.m} is the public API; {@code com.senior.ordertown.m.internal..} is private. The
 * shared kernel is {@code com.senior.ordertown.shared} (framework-free except {@code shared.web}); the composition root
 * is {@code com.senior.ordertown.platform}. Allowed edges: ordering to catalog, inventory and shared; every other
 * module to shared only; shared to nothing; platform to every module API and shared.
 *
 * <p>Why several rules instead of one: MR1 (nobody uses another module's internals) does NOT forbid a module from using
 * another module's PUBLIC API, so a catalog class that calls the ordering API passes MR1 and is caught only by MR3 (the
 * declared edges) and MR2 (the cycle with the real ordering to catalog edge). Each rule has its own reason.
 *
 * <p>Package patterns are fully qualified on purpose: ArchUnit also matches dependency TARGETS by name, so a loose
 * pattern such as {@code ..web..} would match {@code org.springframework.web}.
 *
 * <p>Honest limit (known defect 6): ArchUnit checks static class-file dependencies only. Reflection, wiring by bean
 * name, event payloads by string and runtime proxies are invisible to it. UNVERIFIED (C-02): the ArchUnit 1.4.1 API
 * names used here and its behaviour on an empty selection (the guard tests of {@code ModuleBoundaryTest} exist so that
 * no rule silently judges nothing).
 */
public final class ArchitectureRules {

    /** The root package of the modular app. */
    public static final String ROOT = "com.senior.ordertown";

    /** The five business modules, in the order of the brief. */
    public static final List<String> MODULES = List.of("catalog", "ordering", "inventory", "billing", "fulfilment");

    private static final String SHARED = ROOT + ".shared..";
    private static final String SHARED_WEB = ROOT + ".shared.web..";
    private static final String PLATFORM = ROOT + ".platform..";
    private static final String REMOTE_ADAPTER = ROOT + ".fulfilment.internal.remote..";

    private ArchitectureRules() {
    }

    /** The production classes only: probe classes and every other test class are excluded. */
    public static JavaClasses productionClasses() {
        return new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages(ROOT);
    }

    /** Package pattern of a whole module: its API root and every subpackage. */
    private static String module(String m) {
        return ROOT + "." + m + "..";
    }

    /** Package pattern of the private part of a module. */
    private static String internal(String m) {
        return ROOT + "." + m + ".internal..";
    }

    // ---------------------------------------------------------------- MR1: internals stay private

    private static ArchRule internalIsPrivate(String m) {
        return noClasses().that().resideOutsideOfPackage(module(m))
                .should().dependOnClassesThat().resideInAPackage(internal(m))
                .as("MR1 (" + m + "): no class outside module " + m + " uses " + m + ".internal..")
                .because("the internal package of a module is its private implementation; "
                        + "other modules and the platform may only use the public API in the module root package");
    }

    /** MR1 for catalog. */
    public static ArchRule mr1CatalogInternalIsPrivate() {
        return internalIsPrivate("catalog");
    }

    /** MR1 for ordering. */
    public static ArchRule mr1OrderingInternalIsPrivate() {
        return internalIsPrivate("ordering");
    }

    /** MR1 for inventory. */
    public static ArchRule mr1InventoryInternalIsPrivate() {
        return internalIsPrivate("inventory");
    }

    /** MR1 for billing. */
    public static ArchRule mr1BillingInternalIsPrivate() {
        return internalIsPrivate("billing");
    }

    /** MR1 for fulfilment. */
    public static ArchRule mr1FulfilmentInternalIsPrivate() {
        return internalIsPrivate("fulfilment");
    }

    // ---------------------------------------------------------------- MR2: no cycles between top-level slices

    /** MR2: the top-level slices (catalog, ordering, inventory, billing, fulfilment, shared, platform) form no cycle. */
    public static ArchRule mr2TopLevelSlicesAreFreeOfCycles() {
        return slices().matching(ROOT + ".(*)..")
                .should().beFreeOfCycles()
                .as("MR2: the top-level slices (modules, shared, platform) are free of cycles")
                .because("a cycle between two modules means neither can be understood, changed, tested or extracted without the other");
    }

    // ---------------------------------------------------------------- MR3: only the declared module dependencies

    private static ArchRule onlyDeclaredDependencies(String m, String allowedText, String... forbiddenPackages) {
        return noClasses().that().resideInAPackage(module(m))
                .should().dependOnClassesThat().resideInAnyPackage(forbiddenPackages)
                .as("MR3 (" + m + "): module " + m + " depends only on " + allowedText)
                .because("the declared edges of the module map are the architecture; "
                        + "every other cooperation goes through domain events and the shared kernel ports");
    }

    /** MR3 for catalog: shared only. */
    public static ArchRule mr3CatalogDependsOnSharedOnly() {
        return onlyDeclaredDependencies("catalog", "shared",
                module("ordering"), module("inventory"), module("billing"), module("fulfilment"), PLATFORM);
    }

    /** MR3 for inventory: shared only. */
    public static ArchRule mr3InventoryDependsOnSharedOnly() {
        return onlyDeclaredDependencies("inventory", "shared",
                module("catalog"), module("ordering"), module("billing"), module("fulfilment"), PLATFORM);
    }

    /** MR3 for billing: shared only. */
    public static ArchRule mr3BillingDependsOnSharedOnly() {
        return onlyDeclaredDependencies("billing", "shared",
                module("catalog"), module("ordering"), module("inventory"), module("fulfilment"), PLATFORM);
    }

    /** MR3 for fulfilment: shared only. */
    public static ArchRule mr3FulfilmentDependsOnSharedOnly() {
        return onlyDeclaredDependencies("fulfilment", "shared",
                module("catalog"), module("ordering"), module("inventory"), module("billing"), PLATFORM);
    }

    /** MR3 for ordering: catalog, inventory and shared (the two synchronous API edges). */
    public static ArchRule mr3OrderingDependsOnCatalogInventoryAndSharedOnly() {
        return onlyDeclaredDependencies("ordering", "catalog, inventory and shared",
                module("billing"), module("fulfilment"), PLATFORM);
    }

    /** MR3 for the shared kernel: it depends on no module and not on the platform. */
    public static ArchRule mr3SharedKernelDependsOnNoModule() {
        return noClasses().that().resideInAPackage(SHARED)
                .should().dependOnClassesThat().resideInAnyPackage(
                        module("catalog"), module("ordering"), module("inventory"), module("billing"),
                        module("fulfilment"), PLATFORM)
                .as("MR3 (shared): the shared kernel depends on no module and not on the platform")
                .because("the published language must be usable by every module without dragging a module or the composition root along");
    }

    // ---------------------------------------------------------------- MR4: framework-free shared kernel

    /** MR4: the shared kernel, outside {@code shared.web}, has no Spring, Jackson 3 or Jakarta dependency. */
    public static ArchRule mr4SharedKernelIsFrameworkFree() {
        return noClasses().that().resideInAPackage(SHARED).and().resideOutsideOfPackage(SHARED_WEB)
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "tools.jackson..", "jakarta..")
                .as("MR4: the shared kernel (outside shared.web) has no org.springframework, tools.jackson or jakarta dependency")
                .because("events, errors and ports are the published language of the modules; they must stay plain Java "
                        + "so that every module can be tested and extracted without a web stack");
    }

    // ---------------------------------------------------------------- MR5: API does not depend on its own internal

    private static ArchRule apiDoesNotDependOnItsInternal(String m) {
        return noClasses().that().resideInAPackage(module(m)).and().resideOutsideOfPackage(internal(m))
                .should().dependOnClassesThat().resideInAPackage(internal(m))
                .as("MR5 (" + m + "): the API of module " + m + " does not depend on " + m + ".internal..")
                .because("an API type that mentions an internal type leaks the implementation: every caller would then depend on it");
    }

    /** MR5 for catalog. */
    public static ArchRule mr5CatalogApiDoesNotDependOnItsInternal() {
        return apiDoesNotDependOnItsInternal("catalog");
    }

    /** MR5 for ordering. */
    public static ArchRule mr5OrderingApiDoesNotDependOnItsInternal() {
        return apiDoesNotDependOnItsInternal("ordering");
    }

    /** MR5 for inventory. */
    public static ArchRule mr5InventoryApiDoesNotDependOnItsInternal() {
        return apiDoesNotDependOnItsInternal("inventory");
    }

    /** MR5 for billing. */
    public static ArchRule mr5BillingApiDoesNotDependOnItsInternal() {
        return apiDoesNotDependOnItsInternal("billing");
    }

    /** MR5 for fulfilment. */
    public static ArchRule mr5FulfilmentApiDoesNotDependOnItsInternal() {
        return apiDoesNotDependOnItsInternal("fulfilment");
    }

    // ---------------------------------------------------------------- MR6, MR7, MR8

    /** MR6: {@code java.net.http} is used only by the remote fulfilment adapter. */
    public static ArchRule mr6HttpClientOnlyInTheRemoteAdapter() {
        return noClasses().that().resideOutsideOfPackage(REMOTE_ADAPTER)
                .should().dependOnClassesThat().resideInAPackage("java.net.http..")
                .as("MR6: java.net.http is used only in fulfilment.internal.remote")
                .because("a network call hides behind FulfilmentPort in exactly one adapter; "
                        + "any other class with an HTTP client is a second, unplanned remote dependency");
    }

    /** MR7: no module depends on the platform (the composition root knows the modules, never the reverse). */
    public static ArchRule mr7ModulesDoNotDependOnThePlatform() {
        return noClasses().that().resideInAnyPackage(
                        module("catalog"), module("ordering"), module("inventory"), module("billing"), module("fulfilment"))
                .should().dependOnClassesThat().resideInAPackage(PLATFORM)
                .as("MR7: no module depends on the platform")
                .because("the platform is the composition root and cross-cutting infrastructure: it wires the modules, "
                        + "a module that knows it can no longer be extracted or tested alone");
    }

    /** MR8: a {@code @RestController} lives in a module's {@code internal.web} package or in {@code platform.web}. */
    public static ArchRule mr8RestControllersLiveInWebPackages() {
        return classes().that().areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
                .should().resideInAnyPackage("..internal.web..", "..platform.web..")
                .as("MR8: @RestController classes reside in ..internal.web.. or ..platform.web..")
                .because("HTTP endpoints are private module internals (or platform endpoints); "
                        + "a controller in an API package would make the web stack part of the published API");
    }

    // ---------------------------------------------------------------- all rules

    /** Every rule above, in the order MR1..MR8 (used by the control test of the probe test class). */
    public static List<ArchRule> allRules() {
        return List.of(
                mr1CatalogInternalIsPrivate(), mr1OrderingInternalIsPrivate(), mr1InventoryInternalIsPrivate(),
                mr1BillingInternalIsPrivate(), mr1FulfilmentInternalIsPrivate(),
                mr2TopLevelSlicesAreFreeOfCycles(),
                mr3CatalogDependsOnSharedOnly(), mr3InventoryDependsOnSharedOnly(), mr3BillingDependsOnSharedOnly(),
                mr3FulfilmentDependsOnSharedOnly(), mr3OrderingDependsOnCatalogInventoryAndSharedOnly(),
                mr3SharedKernelDependsOnNoModule(),
                mr4SharedKernelIsFrameworkFree(),
                mr5CatalogApiDoesNotDependOnItsInternal(), mr5OrderingApiDoesNotDependOnItsInternal(),
                mr5InventoryApiDoesNotDependOnItsInternal(), mr5BillingApiDoesNotDependOnItsInternal(),
                mr5FulfilmentApiDoesNotDependOnItsInternal(),
                mr6HttpClientOnlyInTheRemoteAdapter(),
                mr7ModulesDoNotDependOnThePlatform(),
                mr8RestControllersLiveInWebPackages());
    }
}
