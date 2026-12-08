package com.senior.pocketbank.architecture;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

import org.junit.jupiter.api.Test;

/**
 * Proves that every rule of {@link ArchitectureRules} can FAIL: each probe is a deliberately violating, test-only class
 * (under a {@code probe} subpackage of the layer it pretends to violate; never instantiated, no annotation). The test
 * imports ONLY the probe packages, so the production rules in {@link ArchitectureTest} never see them. The targets of a
 * probe's dependencies are not imported: ArchUnit matches them by class name. A passing probe test therefore means "the
 * rule reports this violation, and the report names the probe class", which also rules out a rule that fails for an
 * unrelated reason (for example an empty selection). The cycle probe is the exception: slices need both ends imported, so
 * both probe packages are. GENERATED / NOT EXECUTED; ArchUnit 1.4.1 API names are UNVERIFIED (check C-02).
 */
class ArchitectureViolationProbeTest {

    private static final String ROOT = "com.senior.pocketbank.";
    private static final String DOMAIN_PROBES = ROOT + "domain.probe";
    private static final String APPLICATION_PROBES = ROOT + "application.probe";
    private static final String WEB_PROBES = ROOT + "adapter.in.web.probe";
    private static final String JDBC_PROBES = ROOT + "adapter.out.persistence.jdbc.probe";
    private static final String MEMORY_PROBES = ROOT + "adapter.out.persistence.memory.probe";
    private static final String FAULT_PROBES = ROOT + "adapter.out.fault.probe";

    private static JavaClasses probes(String... packages) {
        return new ClassFileImporter().importPackages(packages);
    }

    /** The rule must throw, and its report must name the probe class that is meant to trigger it. */
    private static void assertViolates(ArchRule rule, JavaClasses classes, String probeSimpleName) {
        AssertionError error = assertThrows(AssertionError.class, () -> rule.check(classes),
                "the rule must fail for probe " + probeSimpleName);
        assertTrue(error.getMessage().contains(probeSimpleName),
                "the report must name " + probeSimpleName + " but was: " + error.getMessage());
    }

    @Test
    void r1DomainToApplicationIsReported() {
        assertViolates(ArchitectureRules.domainDependsOnlyOnJava(), probes(DOMAIN_PROBES), "DomainUsesApplication");
    }

    @Test
    void r2ApplicationToAdapterIsReported() {
        assertViolates(ArchitectureRules.applicationDependsOnlyOnDomainAndJava(), probes(APPLICATION_PROBES),
                "ApplicationUsesAdapter");
    }

    @Test
    void r3DomainToSqlIsReported() {
        assertViolates(ArchitectureRules.coreHasNoFrameworkJakartaOrSqlImports(), probes(DOMAIN_PROBES), "DomainUsesSql");
    }

    @Test
    void r3ApplicationToSpringIsReported() {
        assertViolates(ArchitectureRules.coreHasNoFrameworkJakartaOrSqlImports(), probes(APPLICATION_PROBES),
                "ApplicationUsesSpring");
    }

    @Test
    void r4WebToOutputPortIsReported() {
        assertViolates(ArchitectureRules.inputAdaptersUseOnlyInputPorts(), probes(WEB_PROBES), "WebUsesOutputPort");
    }

    @Test
    void r4WebToServiceIsReported() {
        assertViolates(ArchitectureRules.inputAdaptersUseOnlyInputPorts(), probes(WEB_PROBES), "WebUsesService");
    }

    @Test
    void r4WebToPersistenceAdapterIsReported() {
        assertViolates(ArchitectureRules.inputAdaptersUseOnlyInputPorts(), probes(WEB_PROBES), "WebUsesPersistenceAdapter");
    }

    @Test
    void r4WebToBootstrapIsReported() {
        assertViolates(ArchitectureRules.inputAdaptersUseOnlyInputPorts(), probes(WEB_PROBES), "WebUsesBootstrap");
    }

    @Test
    void r5PersistenceAdapterToServiceIsReported() {
        assertViolates(ArchitectureRules.outputAdaptersDependOnlyOnOutputPortsAndDomain(), probes(JDBC_PROBES),
                "JdbcUsesService");
    }

    @Test
    void r6aJdbcToMemoryIsReported() {
        assertViolates(ArchitectureRules.jdbcAdaptersDoNotUseMemoryAdapters(), probes(JDBC_PROBES), "JdbcUsesMemory");
    }

    @Test
    void r6bMemoryToJdbcIsReported() {
        assertViolates(ArchitectureRules.memoryAdaptersDoNotUseJdbcAdapters(), probes(MEMORY_PROBES), "MemoryUsesJdbc");
    }

    @Test
    void r7FaultToPersistenceIsReported() {
        assertViolates(ArchitectureRules.faultAdapterIsIndependent(), probes(FAULT_PROBES), "FaultUsesPersistence");
    }

    @Test
    void r8PersistenceToFaultIsReported() {
        assertViolates(ArchitectureRules.persistenceAdaptersDoNotUseOtherAdapters(), probes(MEMORY_PROBES),
                "PersistenceUsesFault");
    }

    @Test
    void r9AdapterToBootstrapIsReported() {
        assertViolates(ArchitectureRules.onlyBootstrapDependsOnBootstrap(), probes(FAULT_PROBES), "FaultUsesBootstrap");
    }

    @Test
    void r10CycleBetweenDomainAndApplicationIsReported() {
        // Slices are built from imported classes only, so both ends of the cycle are imported; the report is not
        // checked for a class name here, only that the rule fails.
        ArchRule rule = ArchitectureRules.noCyclesBetweenTopLevelPackages();
        JavaClasses cycle = probes(DOMAIN_PROBES, APPLICATION_PROBES);
        assertThrows(AssertionError.class, () -> rule.check(cycle), "the cycle probe must be reported");
    }
}
