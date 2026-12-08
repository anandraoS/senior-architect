package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Proves that every rule of {@link ArchitectureRules} CAN fail: each test imports ONLY a probe package (a test-only class
 * that deliberately violates the rule, see the header of each probe) and expects ArchUnit to throw an
 * {@link AssertionError}. A rule that never fails would give false confidence; this is the guard against that.
 * UNVERIFIED (C-02): the ArchUnit 1.4.1 API names used here.
 */
class ArchitectureViolationProbeTest {

    private static final String ROOT = "com.senior.pocketbank.";

    private static JavaClasses probe(String subpackage) {
        return new ClassFileImporter().importPackages(ROOT + subpackage);
    }

    private static void assertRuleFails(ArchRule rule, String probePackage) {
        assertThrows(AssertionError.class, () -> rule.check(probe(probePackage)),
                "the rule must reject the probe in " + probePackage);
    }

    @Test
    void probesAreTestOnlyAndAbsentFromTheProductionImport() {
        JavaClasses production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages(ROOT + "entity.probe", ROOT + "usecase.probe", ROOT + "adapter.web.probe",
                        ROOT + "adapter.persistence.memory.probe", ROOT + "adapter.persistence.jdbc.probe");
        assertEquals(0, production.size(), "probe classes must never be part of the production class set");
    }

    @Test
    void r1FailsForAnEntityThatDependsOnAUseCase() {
        assertRuleFails(ArchitectureRules.entityDependsOnlyOnJava(), "entity.probe.usecasedep");
    }

    @Test
    void r1FailsForAnEntityThatUsesTheServletApi() {
        assertRuleFails(ArchitectureRules.entityDependsOnlyOnJava(), "entity.probe.jakartause");
    }

    @Test
    void r2FailsForAUseCaseThatDependsOnAnAdapter() {
        assertRuleFails(ArchitectureRules.usecaseDependsOnlyOnEntityAndJava(), "usecase.probe.adapterdep");
    }

    @Test
    void r2FailsForAUseCaseThatUsesSpring() {
        assertRuleFails(ArchitectureRules.usecaseDependsOnlyOnEntityAndJava(), "usecase.probe.springuse");
    }

    @Test
    void r3FailsForAnAdapterThatNamesTheRootApplication() {
        assertRuleFails(ArchitectureRules.adaptersDependInwardOrOnLibraries(), "adapter.web.probe.applicationdep");
    }

    @Test
    void r4aFailsForTheWebAdapterThatUsesAPersistenceAdapter() {
        assertRuleFails(ArchitectureRules.webDoesNotDependOnPersistence(), "adapter.web.probe.persistencedep");
    }

    @Test
    void r4bFailsForAPersistenceAdapterThatUsesTheWebAdapter() {
        assertRuleFails(ArchitectureRules.persistenceDoesNotDependOnWeb(), "adapter.persistence.memory.probe.webdep");
    }

    @Test
    void r4cFailsForTheJdbcAdapterThatUsesTheMemoryAdapter() {
        assertRuleFails(ArchitectureRules.jdbcDoesNotDependOnMemory(), "adapter.persistence.jdbc.probe.memorydep");
    }

    @Test
    void r4dFailsForTheMemoryAdapterThatUsesTheJdbcAdapter() {
        assertRuleFails(ArchitectureRules.memoryDoesNotDependOnJdbc(), "adapter.persistence.memory.probe.jdbcdep");
    }

    @Test
    void r5FailsForAnAdapterThatDependsOnTheFrameworkRing() {
        assertRuleFails(ArchitectureRules.frameworkIsReferencedOnlyFromFrameworkAndRoot(), "adapter.web.probe.frameworkdep");
    }

    @Test
    void r6FailsForSpringInTheUseCaseRing() {
        assertRuleFails(ArchitectureRules.innerRingsHaveNoFrameworkImports(), "usecase.probe.springuse");
    }

    @Test
    void r6FailsForJavaSqlInTheUseCaseRing() {
        assertRuleFails(ArchitectureRules.innerRingsHaveNoFrameworkImports(), "usecase.probe.sqluse");
    }

    @Test
    void r6FailsForJakartaInTheEntityRing() {
        assertRuleFails(ArchitectureRules.innerRingsHaveNoFrameworkImports(), "entity.probe.jakartause");
    }

    @Test
    void r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt() {
        // documents why R6 exists next to R2: java.sql is under java.., so the dependency-only rule lets it through
        ArchitectureRules.usecaseDependsOnlyOnEntityAndJava().check(probe("usecase.probe.sqluse"));
    }
}
