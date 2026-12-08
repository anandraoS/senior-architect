package com.senior.pocketbank;

import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.library.Architectures;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;

/**
 * Shared helper (NOT a test): the architecture rules of the ONION variant as static factories. The same rule object is
 * checked against the production classes ({@code ArchitectureTest}) and against deliberately violating probe classes
 * ({@code ArchitectureViolationProbeTest}), so a rule that silently stopped checking anything would be noticed.
 *
 * <p>ArchUnit 1.4.1 is UNVERIFIED (check C-02). Doubts are listed in the report of the author and in the Javadoc below.
 */
public final class ArchitectureRules {

    private static final String ROOT = "com.senior.pocketbank";

    private ArchitectureRules() {
    }

    /**
     * The onion ring rule: domain model in the centre, then domain services (repository interfaces and domain services),
     * then application services, then the adapters (web, jdbc, memory, config) which may use every inner ring but not each
     * other. Layers are optional so that the same rule can run against a probe that contains only some rings; a separate
     * test proves that every ring of the production code is populated.
     *
     * <p>Note on {@code config}: in ArchUnit's onion rule an adapter may not be accessed by any other layer, which also
     * means the configuration adapter must not reference the JDBC or memory adapter classes. That is why the persistence
     * adapters register themselves with {@code @ConditionalOnProperty} and {@code AppConfig} only sees the interfaces.
     *
     * @return the rule
     */
    public static ArchRule onionRings() {
        ArchRule onion = Architectures.onionArchitecture()
                .domainModels("..core.model..")
                .domainServices("..core.repository..", "..core.service..")
                .applicationServices("..application..")
                .adapter("web", "..infrastructure.web..")
                .adapter("jdbc", "..infrastructure.persistence.jdbc..")
                .adapter("memory", "..infrastructure.persistence.memory..")
                .adapter("config", "..infrastructure.config..")
                .withOptionalLayers(true);
        return onion
                .as("Onion architecture: domain model, domain services, application services, then the adapters")
                .because("dependencies point inward only: the centre knows nothing of the rings around it, and adapters "
                        + "never depend on one another");
    }

    /**
     * No framework or database API in the two inner groups of rings.
     *
     * @return the rule
     */
    public static ArchRule innerRingsAreFrameworkFree() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage("..core..", "..application..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta..", "java.sql..", "javax.sql..")
                .as("core and application use no org.springframework, jakarta, java.sql or javax.sql class")
                .because("the business logic must compile and run without a container, a servlet API or a JDBC driver");
    }

    /**
     * The centre ring depends on the JDK and on itself only.
     *
     * @return the rule
     */
    public static ArchRule modelIsSelfContained() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..core.model..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..core.model..")
                .as("core.model depends on java.* and on core.model only")
                .because("the domain model is the centre: it may not know domain services, the application or the outside");
    }

    /**
     * No package cycle between the three top-level rings.
     *
     * @return the rule
     */
    public static ArchRule noRingCycles() {
        ArchRule slices = SlicesRuleDefinition.slices()
                .matching(ROOT + ".(*)..")
                .should().beFreeOfCycles();
        return slices
                .as("core, application and infrastructure form no package cycle")
                .because("a cycle between rings would make the inward-only dependency rule meaningless");
    }
}
