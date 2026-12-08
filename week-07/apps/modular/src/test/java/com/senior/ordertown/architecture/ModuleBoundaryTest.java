package com.senior.ordertown.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;

/**
 * Role: architecture test (fitness function) of the modular app. Runs every rule MR1..MR8 of
 * {@link ArchitectureRules} against the PRODUCTION classes only: {@code ImportOption.DoNotIncludeTests} removes the test
 * classes, and with them the violating probes of {@code ModuleBoundaryViolationProbeTest}. Each rule is its own test, so a
 * failure names the rule. No Spring context is started.
 *
 * <p>The guard tests come first in spirit: a rule over an empty selection proves nothing (and ArchUnit may even fail on
 * an empty selection, UNVERIFIED C-02), so each rule group has a guard that the selection it judges is non-empty. A wrong
 * package, a renamed module or a different build layout fails a guard instead of silently weakening a rule.
 */
class ModuleBoundaryTest {

    private static final String ROOT = ArchitectureRules.ROOT + ".";

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = ArchitectureRules.productionClasses();
    }

    /** Number of imported production classes whose fully qualified name starts with the prefix. */
    private static long countIn(String namePrefix) {
        long count = 0;
        for (var javaClass : production) {
            if (javaClass.getName().startsWith(namePrefix)) {
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------ guards (selections are non-empty)

    @Test
    void guardProductionImportIsNotEmptyAndHoldsNoProbe() {
        assertTrue(production.size() > 25, "production classes imported: " + production.size());
        long probes = 0;
        for (var javaClass : production) {
            if (javaClass.getName().contains(".probe.")) {
                probes++;
            }
        }
        assertEquals(0L, probes, "no probe class may be part of the production import");
    }

    @Test
    void guardEveryModuleHasApiAndInternalClasses() {
        // protects MR1, MR3 and MR5: each of them selects the API classes or the internal classes of every module
        for (String module : ArchitectureRules.MODULES) {
            long internal = countIn(ROOT + module + ".internal.");
            long all = countIn(ROOT + module + ".");
            assertTrue(internal > 0, "module " + module + " has internal classes: " + internal);
            assertTrue(all - internal > 0, "module " + module + " has API classes outside internal: " + (all - internal));
        }
    }

    @Test
    void guardEverySliceAndThePlatformExist() {
        // protects MR2 (slices) and MR7 (platform is the forbidden target, modules the selection)
        for (String slice : new String[] {"catalog", "ordering", "inventory", "billing", "fulfilment", "shared", "platform"}) {
            assertTrue(countIn(ROOT + slice + ".") > 0, "slice " + slice + " has classes");
        }
    }

    @Test
    void guardSharedKernelAndItsWebSupportBothExist() {
        // protects MR3 (shared) and MR4: the kernel outside shared.web is what MR4 judges
        long shared = countIn(ROOT + "shared.");
        long web = countIn(ROOT + "shared.web.");
        assertTrue(web > 0, "shared.web has classes: " + web);
        assertTrue(shared - web > 0, "the framework-free kernel has classes outside shared.web: " + (shared - web));
    }

    @Test
    void guardRestControllersExist() {
        // protects MR8: five module controllers plus the lab controller are expected (at least five are required here)
        long controllers = 0;
        for (var javaClass : production) {
            if (javaClass.isAnnotatedWith("org.springframework.web.bind.annotation.RestController")) {
                controllers++;
            }
        }
        assertTrue(controllers >= 5, "@RestController classes found: " + controllers);
    }

    @Test
    void guardRemoteAdapterExistsAndReallyUsesTheHttpClient() {
        // protects MR6: the rule is only meaningful when the one allowed user of java.net.http exists and uses it
        long remoteClasses = countIn(ROOT + "fulfilment.internal.remote.");
        assertTrue(remoteClasses > 0, "fulfilment.internal.remote has classes: " + remoteClasses);
        boolean usesHttpClient = false;
        for (var javaClass : production) {
            if (!javaClass.getName().startsWith(ROOT + "fulfilment.internal.remote.")) {
                continue;
            }
            for (var dependency : javaClass.getDirectDependenciesFromSelf()) {
                if (dependency.getTargetClass().getName().startsWith("java.net.http.")) {
                    usesHttpClient = true;
                }
            }
        }
        assertTrue(usesHttpClient, "a class in fulfilment.internal.remote depends on java.net.http");
    }

    // ------------------------------------------------------------------ MR1

    @Test
    void mr1CatalogInternalIsPrivate() {
        ArchitectureRules.mr1CatalogInternalIsPrivate().check(production);
    }

    @Test
    void mr1OrderingInternalIsPrivate() {
        ArchitectureRules.mr1OrderingInternalIsPrivate().check(production);
    }

    @Test
    void mr1InventoryInternalIsPrivate() {
        ArchitectureRules.mr1InventoryInternalIsPrivate().check(production);
    }

    @Test
    void mr1BillingInternalIsPrivate() {
        ArchitectureRules.mr1BillingInternalIsPrivate().check(production);
    }

    @Test
    void mr1FulfilmentInternalIsPrivate() {
        ArchitectureRules.mr1FulfilmentInternalIsPrivate().check(production);
    }

    // ------------------------------------------------------------------ MR2

    @Test
    void mr2TopLevelSlicesAreFreeOfCycles() {
        ArchitectureRules.mr2TopLevelSlicesAreFreeOfCycles().check(production);
    }

    // ------------------------------------------------------------------ MR3

    @Test
    void mr3CatalogDependsOnSharedOnly() {
        ArchitectureRules.mr3CatalogDependsOnSharedOnly().check(production);
    }

    @Test
    void mr3InventoryDependsOnSharedOnly() {
        ArchitectureRules.mr3InventoryDependsOnSharedOnly().check(production);
    }

    @Test
    void mr3BillingDependsOnSharedOnly() {
        ArchitectureRules.mr3BillingDependsOnSharedOnly().check(production);
    }

    @Test
    void mr3FulfilmentDependsOnSharedOnly() {
        ArchitectureRules.mr3FulfilmentDependsOnSharedOnly().check(production);
    }

    @Test
    void mr3OrderingDependsOnCatalogInventoryAndSharedOnly() {
        ArchitectureRules.mr3OrderingDependsOnCatalogInventoryAndSharedOnly().check(production);
    }

    @Test
    void mr3SharedKernelDependsOnNoModule() {
        ArchitectureRules.mr3SharedKernelDependsOnNoModule().check(production);
    }

    // ------------------------------------------------------------------ MR4

    @Test
    void mr4SharedKernelIsFrameworkFree() {
        ArchitectureRules.mr4SharedKernelIsFrameworkFree().check(production);
    }

    // ------------------------------------------------------------------ MR5

    @Test
    void mr5CatalogApiDoesNotDependOnItsInternal() {
        ArchitectureRules.mr5CatalogApiDoesNotDependOnItsInternal().check(production);
    }

    @Test
    void mr5OrderingApiDoesNotDependOnItsInternal() {
        ArchitectureRules.mr5OrderingApiDoesNotDependOnItsInternal().check(production);
    }

    @Test
    void mr5InventoryApiDoesNotDependOnItsInternal() {
        ArchitectureRules.mr5InventoryApiDoesNotDependOnItsInternal().check(production);
    }

    @Test
    void mr5BillingApiDoesNotDependOnItsInternal() {
        ArchitectureRules.mr5BillingApiDoesNotDependOnItsInternal().check(production);
    }

    @Test
    void mr5FulfilmentApiDoesNotDependOnItsInternal() {
        ArchitectureRules.mr5FulfilmentApiDoesNotDependOnItsInternal().check(production);
    }

    // ------------------------------------------------------------------ MR6, MR7, MR8

    @Test
    void mr6HttpClientOnlyInTheRemoteAdapter() {
        ArchitectureRules.mr6HttpClientOnlyInTheRemoteAdapter().check(production);
    }

    @Test
    void mr7ModulesDoNotDependOnThePlatform() {
        ArchitectureRules.mr7ModulesDoNotDependOnThePlatform().check(production);
    }

    @Test
    void mr8RestControllersLiveInWebPackages() {
        ArchitectureRules.mr8RestControllersLiveInWebPackages().check(production);
    }
}
