package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Architecture test of the ONION variant: every rule of {@link ArchitectureRules} must hold for the PRODUCTION classes
 * (test classes, and with them the probes, are excluded by {@code ImportOption.DoNotIncludeTests}). Each rule has its own
 * test method. ArchUnit sees static class-file dependencies only (known defect 7): reflection, Spring wiring by name and SQL
 * text are invisible to it.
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
    void onionRingsHold() {
        ArchitectureRules.onionRings().check(production);
    }

    @Test
    void innerRingsAreFrameworkFree() {
        ArchitectureRules.innerRingsAreFrameworkFree().check(production);
    }

    @Test
    void modelIsSelfContained() {
        ArchitectureRules.modelIsSelfContained().check(production);
    }

    @Test
    void ringsFormNoCycle() {
        ArchitectureRules.noRingCycles().check(production);
    }

    /**
     * The onion rule runs with optional layers (so it can also run against probes); this test closes the gap by proving
     * that every ring of the production code really contains classes, so the rules above are not vacuous.
     */
    @Test
    void everyRingOfTheProductionCodeIsPopulated() {
        List<String> rings = List.of(
                "com.senior.pocketbank.core.model",
                "com.senior.pocketbank.core.repository",
                "com.senior.pocketbank.core.service",
                "com.senior.pocketbank.application",
                "com.senior.pocketbank.infrastructure.web",
                "com.senior.pocketbank.infrastructure.persistence.jdbc",
                "com.senior.pocketbank.infrastructure.persistence.memory",
                "com.senior.pocketbank.infrastructure.config");
        for (String ring : rings) {
            boolean populated = StreamSupport.stream(production.spliterator(), false)
                    .anyMatch(javaClass -> javaClass.getPackageName().equals(ring));
            assertTrue(populated, "no production class in " + ring);
        }
    }
}
