package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.model.probe.ModelUsesSpringProbe;
import com.senior.pocketbank.repository.probe.CycleRepositoryProbe;
import com.senior.pocketbank.repository.probe.RepositoryUsesWebProbe;
import com.senior.pocketbank.service.probe.CycleServiceProbe;
import com.senior.pocketbank.service.probe.ServiceUsesWebProbe;
import com.senior.pocketbank.web.ApiError;
import com.senior.pocketbank.web.probe.WebUsesRepositoryProbe;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Proves that every architecture rule can FAIL (role: probe test; no Spring context, no database). Each test runs ONE rule
 * of {@link ArchitectureRules} against ONE deliberately violating test-only class from a {@code probe} package and expects
 * an {@link AssertionError} that names the probe. A rule that never fails on a violation would be decoration.
 *
 * <p>The probes are imported class by class, not by package, because a layered-architecture rule evaluates the classes
 * that are ACCESSED (the layer's members), so the accessed production class {@link ApiError} must be part of the import
 * for the layered probe; for the {@code noClasses()} rules the target needs no import, ArchUnit matches it by name.
 * The production rules never see the probes ({@code ImportOption.DoNotIncludeTests}).
 * UNVERIFIED (C-02): the ArchUnit API names and the exact text of violation messages (the tests only look for "Probe").
 */
class ArchitectureViolationProbeTest {

    private static JavaClasses classes(Class<?>... classes) {
        return new ClassFileImporter().importClasses(classes);
    }

    private static void assertViolated(ArchRule rule, JavaClasses probe, String reason) {
        AssertionError error = assertThrows(AssertionError.class, () -> rule.check(probe), reason);
        assertTrue(error.getMessage().contains("Probe"),
                reason + ": the violation message must name a probe class but was: " + error.getMessage());
    }

    @Test
    void layeredRuleFailsWhenServiceUsesWeb() {
        assertViolated(ArchitectureRules.layeredDependenciesPointDownward(),
                classes(ServiceUsesWebProbe.class, ApiError.class), "service -> web");
    }

    @Test
    void webToRepositoryRuleFailsWhenWebUsesARepository() {
        assertViolated(ArchitectureRules.webMustNotDependOnRepository(),
                classes(WebUsesRepositoryProbe.class), "web -> repository");
    }

    @Test
    void repositoryAndModelToWebRuleFailsWhenRepositoryUsesWeb() {
        assertViolated(ArchitectureRules.repositoryAndModelMustNotDependOnWeb(),
                classes(RepositoryUsesWebProbe.class), "repository -> web");
    }

    @Test
    void cycleRuleFailsWhenServiceAndRepositoryDependOnEachOther() {
        assertViolated(ArchitectureRules.layerPackagesAreFreeOfCycles(),
                classes(CycleServiceProbe.class, CycleRepositoryProbe.class), "service <-> repository");
    }

    @Test
    void modelSpringRuleFailsWhenModelUsesSpring() {
        assertViolated(ArchitectureRules.modelMustNotDependOnSpring(),
                classes(ModelUsesSpringProbe.class), "model -> org.springframework");
    }
}
