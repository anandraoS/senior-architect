package com.senior.ordertown.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.senior.ordertown.billing.internal.probe.BillingTouchesOrderingInternal;
import com.senior.ordertown.catalog.probe.CatalogDependsOnOrdering;
import com.senior.ordertown.fulfilment.probe.FulfilmentDependsOnBilling;
import com.senior.ordertown.inventory.probe.InventoryDependsOnPlatform;
import com.senior.ordertown.ordering.probe.OrderingApiLeaksInternal;
import com.senior.ordertown.ordering.probe.OrderingUsesHttpClient;
import com.senior.ordertown.shared.probe.SharedKernelUsesSpring;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Role: probe test (no Spring context). Proves that every rule MR1..MR7 of {@link ArchitectureRules} CAN fail: each test
 * runs ONE rule against ALL production classes PLUS ONE deliberately violating test-only probe class and expects an
 * {@link AssertionError} that names the probe. A rule that never fails on a violation would be decoration.
 *
 * <p>Importing technique (the one of Week 06's layered probe test, extended). ArchUnit judges only what it IMPORTED.
 * A rule that judges the ACCESSED side (MR1: who uses {@code ordering.internal}) or compares SLICES (MR2: the cycle needs
 * the real ordering to catalog edge) needs BOTH ends in the import: the probe alone would show a dependency on a class
 * that is not part of the set, and a slice cycle needs both slices to exist. Week 06 imported the probe and the accessed
 * production class one by one with {@code importClasses(Class...)}. Here the accessed side can be any module, so the
 * whole production set is imported with {@code ImportOption.DoNotIncludeTests} (probes excluded) and
 * then re-imported class by class, together with the single probe, through {@code importClasses(Class...)}. This keeps
 * exactly one probe in each import (a package import without {@code DoNotIncludeTests} would also pull in every OTHER
 * probe and every test class, and the control would no longer isolate the probe under test).
 *
 * <p>The control test checks every rule on the production classes without any probe, so a failing probe test is a
 * proof about the probe and not about a production defect. Violations are asserted to name the probe class (simple name).
 * UNVERIFIED (C-02): the ArchUnit 1.4.1 API names ({@code JavaClass.reflect()} included) and the text of violation messages.
 */
class ModuleBoundaryViolationProbeTest {

    private static JavaClasses production;
    private static List<Class<?>> productionTypes;

    @BeforeAll
    static void importProduction() {
        production = ArchitectureRules.productionClasses();
        productionTypes = new ArrayList<>();
        for (var javaClass : production) {
            productionTypes.add(javaClass.reflect());
        }
    }

    /** All production classes plus exactly one probe class. */
    private static JavaClasses productionPlus(Class<?> probe) {
        List<Class<?>> all = new ArrayList<>(productionTypes);
        all.add(probe);
        return new ClassFileImporter().importClasses(all.toArray(new Class<?>[0]));
    }

    private static void assertRejected(ArchRule rule, Class<?> probe) {
        AssertionError error = assertThrows(AssertionError.class, () -> rule.check(productionPlus(probe)),
                "the rule must reject " + probe.getSimpleName());
        assertTrue(error.getMessage().contains(probe.getSimpleName()),
                "the violation message must name " + probe.getSimpleName() + " but was: " + error.getMessage());
    }

    // ------------------------------------------------------------------ control and isolation

    @Test
    void controlEveryRulePassesOnTheProductionClassesWithoutAProbe() {
        for (ArchRule rule : ArchitectureRules.allRules()) {
            rule.check(production);
        }
    }

    @Test
    void probesAreTestOnlyAndAbsentFromTheProductionImport() {
        for (Class<?> probe : List.of(BillingTouchesOrderingInternal.class, CatalogDependsOnOrdering.class,
                SharedKernelUsesSpring.class, OrderingApiLeaksInternal.class, OrderingUsesHttpClient.class,
                InventoryDependsOnPlatform.class, FulfilmentDependsOnBilling.class)) {
            long found = 0;
            for (var javaClass : production) {
                if (javaClass.getName().equals(probe.getName())) {
                    found++;
                }
            }
            assertEquals(0L, found, probe.getSimpleName() + " must not be part of the production class set");
        }
    }

    // ------------------------------------------------------------------ MR1, MR3: billing reaches into ordering

    @Test
    void mr1FailsWhenBillingTouchesTheOrderingInternal() {
        assertRejected(ArchitectureRules.mr1OrderingInternalIsPrivate(), BillingTouchesOrderingInternal.class);
    }

    @Test
    void mr3FailsWhenBillingDependsOnOrdering() {
        assertRejected(ArchitectureRules.mr3BillingDependsOnSharedOnly(), BillingTouchesOrderingInternal.class);
    }

    // ------------------------------------------------------------------ MR2, MR3: catalog calls ordering

    @Test
    void mr2FailsWhenCatalogDependsOnOrderingAndClosesACycle() {
        assertRejected(ArchitectureRules.mr2TopLevelSlicesAreFreeOfCycles(), CatalogDependsOnOrdering.class);
    }

    @Test
    void mr3FailsWhenCatalogDependsOnOrdering() {
        assertRejected(ArchitectureRules.mr3CatalogDependsOnSharedOnly(), CatalogDependsOnOrdering.class);
    }

    @Test
    void mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi() {
        // documents why MR2 and MR3 exist beside MR1: a call to another module's PUBLIC API is no MR1 violation
        ArchitectureRules.mr1OrderingInternalIsPrivate().check(productionPlus(CatalogDependsOnOrdering.class));
    }

    // ------------------------------------------------------------------ MR4: the shared kernel uses Spring

    @Test
    void mr4FailsWhenTheSharedKernelUsesSpring() {
        assertRejected(ArchitectureRules.mr4SharedKernelIsFrameworkFree(), SharedKernelUsesSpring.class);
    }

    // ------------------------------------------------------------------ MR5: the ordering API leaks its internal

    @Test
    void mr5FailsWhenTheOrderingApiLeaksAnInternalType() {
        assertRejected(ArchitectureRules.mr5OrderingApiDoesNotDependOnItsInternal(), OrderingApiLeaksInternal.class);
    }

    // ------------------------------------------------------------------ MR6: ordering opens an HTTP client

    @Test
    void mr6FailsWhenOrderingUsesTheHttpClient() {
        assertRejected(ArchitectureRules.mr6HttpClientOnlyInTheRemoteAdapter(), OrderingUsesHttpClient.class);
    }

    // ------------------------------------------------------------------ MR7, MR3: inventory knows the platform

    @Test
    void mr7FailsWhenInventoryDependsOnThePlatform() {
        assertRejected(ArchitectureRules.mr7ModulesDoNotDependOnThePlatform(), InventoryDependsOnPlatform.class);
    }

    @Test
    void mr3FailsWhenInventoryDependsOnThePlatform() {
        assertRejected(ArchitectureRules.mr3InventoryDependsOnSharedOnly(), InventoryDependsOnPlatform.class);
    }

    // ------------------------------------------------------------------ MR3: fulfilment calls billing

    @Test
    void mr3FailsWhenFulfilmentDependsOnBilling() {
        assertRejected(ArchitectureRules.mr3FulfilmentDependsOnSharedOnly(), FulfilmentDependsOnBilling.class);
    }
}
