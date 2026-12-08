package com.senior.pocketbank;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.library.Architectures;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;

/**
 * The architecture rules of the LAYERED variant as static factories (role: shared helper, not a test). The same rule
 * object runs against the production classes in {@code ArchitectureTest} and against a deliberately violating probe class
 * in {@code ArchitectureViolationProbeTest}, which proves that the rule can fail.
 *
 * <p>Package patterns are fully qualified on purpose: {@code ..web..} would also match {@code org.springframework.web},
 * and ArchUnit matches dependency TARGETS by name too.
 *
 * <p>What the rules say about layered code: the dependencies point downward (web, service, repository), the model is
 * passive and free of Spring, and NOTHING forbids the service layer from importing Spring or the repository's concrete
 * classes. That absence is the finding of the week, visible in {@code tools/Compare.java} as framework imports inside the
 * service layer.
 *
 * <p>ArchUnit checks static class-file dependencies only (known defect 7): reflection, bean wiring by name, SQL text and
 * runtime proxies are invisible to it. UNVERIFIED (C-02): the ArchUnit 1.4.1 API names used here.
 */
public final class ArchitectureRules {

    /** The base package of the production code. */
    public static final String ROOT = "com.senior.pocketbank";

    private static final String WEB = ROOT + ".web..";
    private static final String SERVICE = ROOT + ".service..";
    private static final String REPOSITORY = ROOT + ".repository..";
    private static final String MODEL = ROOT + ".model..";
    private static final String CONFIG = ROOT + ".config..";

    private ArchitectureRules() {
    }

    /** The production classes only: the probe classes and every test class are excluded. */
    public static JavaClasses productionClasses() {
        return new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages(ROOT);
    }

    /**
     * Rule 1: the layers and who may access whom. Web is accessed by nobody; service by web (and the config beans that
     * implement its fault seam); repository only by service; model by everybody. Layers are optional so that a probe run,
     * which imports only a few classes, does not fail because a layer is empty.
     */
    public static ArchRule layeredDependenciesPointDownward() {
        return Architectures.layeredArchitecture().consideringAllDependencies()
                .optionalLayer("Web").definedBy(WEB)
                .optionalLayer("Service").definedBy(SERVICE)
                .optionalLayer("Repository").definedBy(REPOSITORY)
                .optionalLayer("Model").definedBy(MODEL)
                .optionalLayer("Config").definedBy(CONFIG)
                .whereLayer("Web").mayNotBeAccessedByAnyLayer()
                .whereLayer("Config").mayOnlyBeAccessedByLayers("Web")
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Web", "Config")
                .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service")
                .whereLayer("Model").mayOnlyBeAccessedByLayers("Web", "Service", "Repository", "Config")
                .as("Layered architecture: web -> service -> repository, model and config at the edges")
                .because("classic n-tier code depends downward only, a lower layer must not know the layer above it");
    }

    /** Rule 2: the web layer talks to the service layer, never to the repositories directly. */
    public static ArchRule webMustNotDependOnRepository() {
        return ArchRuleDefinition.noClasses().that().resideInAPackage(WEB)
                .should().dependOnClassesThat().resideInAPackage(REPOSITORY)
                .as("Web classes must not depend on repository classes")
                .because("a controller that reads tables skips the business rules and the transaction of the service layer");
    }

    /** Rule 3: nothing below the web layer knows the web layer. */
    public static ArchRule repositoryAndModelMustNotDependOnWeb() {
        return ArchRuleDefinition.noClasses().that().resideInAnyPackage(REPOSITORY, MODEL)
                .should().dependOnClassesThat().resideInAPackage(WEB)
                .as("Repository and model classes must not depend on web classes")
                .because("data access and passive data must be usable without HTTP types");
    }

    /** Rule 4: no cycles between the layer packages (web, service, repository, model, config). */
    public static ArchRule layerPackagesAreFreeOfCycles() {
        return SlicesRuleDefinition.slices().matching(ROOT + ".(*)..")
                .should().beFreeOfCycles()
                .as("The layer packages are free of cycles")
                .because("a cycle between layers means neither can be understood, changed or tested without the other");
    }

    /** Rule 5: the model stays passive, it does not import Spring. */
    public static ArchRule modelMustNotDependOnSpring() {
        return ArchRuleDefinition.noClasses().that().resideInAPackage(MODEL)
                .should().dependOnClassesThat().resideInAPackage("org.springframework..")
                .as("Model classes must not depend on org.springframework")
                .because("the layered variant keeps its model passive; the service and repository layers DO depend on Spring");
    }
}
