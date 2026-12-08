package com.senior.pocketbank.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Runs every rule of {@link ArchitectureRules} against the PRODUCTION classes of the hexagonal variant (test classes,
 * including the violation probes, are excluded by {@code ImportOption.DoNotIncludeTests}). One test method per rule, so
 * the count of rules equals the count of tests. The ArchUnit core library is called from plain JUnit (no archunit-junit5).
 * GENERATED / NOT EXECUTED; ArchUnit 1.4.1 API names are UNVERIFIED (check C-02).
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
    void r1DomainDependsOnlyOnJava() {
        ArchitectureRules.domainDependsOnlyOnJava().check(production);
    }

    @Test
    void r2ApplicationDependsOnlyOnDomainAndJava() {
        ArchitectureRules.applicationDependsOnlyOnDomainAndJava().check(production);
    }

    @Test
    void r3CoreHasNoFrameworkJakartaOrSqlImports() {
        ArchitectureRules.coreHasNoFrameworkJakartaOrSqlImports().check(production);
    }

    @Test
    void r4InputAdaptersUseOnlyInputPorts() {
        ArchitectureRules.inputAdaptersUseOnlyInputPorts().check(production);
    }

    @Test
    void r5OutputAdaptersDependOnlyOnOutputPortsAndDomain() {
        ArchitectureRules.outputAdaptersDependOnlyOnOutputPortsAndDomain().check(production);
    }

    @Test
    void r6aJdbcAdaptersDoNotUseMemoryAdapters() {
        ArchitectureRules.jdbcAdaptersDoNotUseMemoryAdapters().check(production);
    }

    @Test
    void r6bMemoryAdaptersDoNotUseJdbcAdapters() {
        ArchitectureRules.memoryAdaptersDoNotUseJdbcAdapters().check(production);
    }

    @Test
    void r7FaultAdapterIsIndependent() {
        ArchitectureRules.faultAdapterIsIndependent().check(production);
    }

    @Test
    void r8PersistenceAdaptersDoNotUseOtherAdapters() {
        ArchitectureRules.persistenceAdaptersDoNotUseOtherAdapters().check(production);
    }

    @Test
    void r9OnlyBootstrapDependsOnBootstrap() {
        ArchitectureRules.onlyBootstrapDependsOnBootstrap().check(production);
    }

    @Test
    void r10NoCyclesBetweenTopLevelPackages() {
        ArchitectureRules.noCyclesBetweenTopLevelPackages().check(production);
    }
}
