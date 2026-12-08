package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Violation probes of the ONION rules (ADR-009): each probe is a test-only class that breaks exactly one rule on purpose,
 * and the matching rule must REPORT it (an AssertionError that names the probe). A rule that never fails proves nothing;
 * this test shows each rule is able to fail.
 *
 * <p>What is imported: ALL production classes plus the one probe package under test (every other test class, and with it
 * every other probe, is left out). The production classes must be part of the import because the onion rule is a layered
 * rule: it is evaluated from the side of the class that is ACCESSED ("this layer may only be accessed by these layers"), so
 * the target of a probe's illegal dependency has to be among the imported classes or the rule has nothing to check. The
 * production code itself satisfies every rule ({@code ArchitectureTest}), so any violation found here comes from the probe,
 * which the assertion on the message confirms. The probes live under {@code src/test/java} in a package named
 * {@code probe} of the ring they pretend to violate.
 */
class ArchitectureViolationProbeTest {

    private static JavaClasses productionPlusProbes(String probePackage) {
        String probeFolder = "/" + probePackage.replace('.', '/') + "/";
        return new ClassFileImporter()
                .withImportOption(location -> !location.contains("/test-classes/") || location.contains(probeFolder))
                .importPackages("com.senior.pocketbank");
    }

    private static void assertViolated(ArchRule rule, String probePackage) {
        JavaClasses classes = productionPlusProbes(probePackage);
        AssertionError violation = assertThrows(AssertionError.class, () -> rule.check(classes),
                "the rule must report the probe in " + probePackage);
        assertTrue(violation.getMessage().contains(probePackage),
                "the violation must come from the probe, but the report was: " + violation.getMessage());
    }

    @Test
    void onionRuleReportsTheModelUsingADomainService() {
        assertViolated(ArchitectureRules.onionRings(), "com.senior.pocketbank.core.model.probe");
    }

    @Test
    void onionRuleReportsADomainServiceUsingTheApplicationRing() {
        assertViolated(ArchitectureRules.onionRings(), "com.senior.pocketbank.core.service.probe");
    }

    @Test
    void onionRuleReportsTheApplicationUsingAnAdapter() {
        assertViolated(ArchitectureRules.onionRings(), "com.senior.pocketbank.application.probe");
    }

    @Test
    void selfContainedModelRuleReportsTheModelUsingADomainService() {
        assertViolated(ArchitectureRules.modelIsSelfContained(), "com.senior.pocketbank.core.model.probe");
    }

    @Test
    void frameworkFreeRuleReportsSpringInTheDomainServiceRing() {
        assertViolated(ArchitectureRules.innerRingsAreFrameworkFree(), "com.senior.pocketbank.core.repository.probe");
    }

    @Test
    void frameworkFreeRuleReportsJavaSqlInTheApplicationRing() {
        assertViolated(ArchitectureRules.innerRingsAreFrameworkFree(), "com.senior.pocketbank.application.probe");
    }
}
