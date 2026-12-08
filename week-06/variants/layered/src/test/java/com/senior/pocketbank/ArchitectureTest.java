package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;

/**
 * Runs the layered variant's architecture rules against the PRODUCTION classes (role: architecture test; no Spring
 * context, no database, so it runs offline). Each rule has its own test method so that the count is visible. The rules
 * themselves live in {@link ArchitectureRules}; {@link ArchitectureViolationProbeTest} proves that each of them can fail.
 *
 * <p>The two guard tests make sure the rules are not vacuous: the import really contains the production classes and does
 * not contain the test-only probe classes. UNVERIFIED (C-02): the ArchUnit API names.
 */
class ArchitectureTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProduction() {
        production = ArchitectureRules.productionClasses();
    }

    @Test
    void guardProductionClassesAreImported() {
        assertTrue(production.contain("com.senior.pocketbank.service.TransferService"), "TransferService imported");
        assertTrue(production.contain("com.senior.pocketbank.web.TransferController"), "TransferController imported");
        assertTrue(production.contain("com.senior.pocketbank.repository.AccountRepository"), "AccountRepository imported");
        assertTrue(production.contain("com.senior.pocketbank.model.Account"), "Account imported");
        assertTrue(production.contain("com.senior.pocketbank.config.LabFaultPoint"), "LabFaultPoint imported");
    }

    @Test
    void guardProbeClassesAreNotInTheProductionImport() {
        assertFalse(production.contain("com.senior.pocketbank.web.probe.WebUsesRepositoryProbe"), "web probe excluded");
        assertFalse(production.contain("com.senior.pocketbank.service.probe.ServiceUsesWebProbe"), "service probe excluded");
        assertFalse(production.contain("com.senior.pocketbank.model.probe.ModelUsesSpringProbe"), "model probe excluded");
    }

    @Test
    void layersDependDownwardOnly() {
        ArchitectureRules.layeredDependenciesPointDownward().check(production);
    }

    @Test
    void webDoesNotDependOnRepository() {
        ArchitectureRules.webMustNotDependOnRepository().check(production);
    }

    @Test
    void repositoryAndModelDoNotDependOnWeb() {
        ArchitectureRules.repositoryAndModelMustNotDependOnWeb().check(production);
    }

    @Test
    void layerPackagesHaveNoCycles() {
        ArchitectureRules.layerPackagesAreFreeOfCycles().check(production);
    }

    @Test
    void modelDoesNotDependOnSpring() {
        ArchitectureRules.modelMustNotDependOnSpring().check(production);
    }
}
