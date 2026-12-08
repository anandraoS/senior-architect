package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.domain.JavaClasses;

/**
 * Runs every rule of {@link ArchitectureRules} against the PRODUCTION classes of the clean variant (test classes, and with
 * them the violating probes, are excluded by {@link ImportOption.DoNotIncludeTests}). Each rule is its own test, so a failure
 * names the rule. No Spring context is started. UNVERIFIED (C-02): the ArchUnit 1.4.1 API names used here.
 */
class ArchitectureTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.senior.pocketbank");
    }

    @Test
    void somethingWasImported() {
        // a rule that checks an empty class set proves nothing, so guard against a wrong package or a wrong build layout
        assertTrue(production.size() > 50, "production classes imported: " + production.size());
    }

    @Test
    void entityDependsOnlyOnJava() {
        ArchitectureRules.entityDependsOnlyOnJava().check(production);
    }

    @Test
    void usecaseDependsOnlyOnEntityAndJava() {
        ArchitectureRules.usecaseDependsOnlyOnEntityAndJava().check(production);
    }

    @Test
    void adaptersDependInwardOrOnLibraries() {
        ArchitectureRules.adaptersDependInwardOrOnLibraries().check(production);
    }

    @Test
    void webDoesNotDependOnPersistence() {
        ArchitectureRules.webDoesNotDependOnPersistence().check(production);
    }

    @Test
    void persistenceDoesNotDependOnWeb() {
        ArchitectureRules.persistenceDoesNotDependOnWeb().check(production);
    }

    @Test
    void jdbcDoesNotDependOnMemory() {
        ArchitectureRules.jdbcDoesNotDependOnMemory().check(production);
    }

    @Test
    void memoryDoesNotDependOnJdbc() {
        ArchitectureRules.memoryDoesNotDependOnJdbc().check(production);
    }

    @Test
    void frameworkIsReferencedOnlyFromFrameworkAndRoot() {
        ArchitectureRules.frameworkIsReferencedOnlyFromFrameworkAndRoot().check(production);
    }

    @Test
    void innerRingsHaveNoFrameworkImports() {
        ArchitectureRules.innerRingsHaveNoFrameworkImports().check(production);
    }
}
