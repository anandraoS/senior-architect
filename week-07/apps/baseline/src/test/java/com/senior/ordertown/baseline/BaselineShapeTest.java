package com.senior.ordertown.baseline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.model.OrderLineRecord;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.service.BillingService;
import com.senior.ordertown.baseline.service.InventoryService;
import com.senior.ordertown.baseline.service.OrderService;
import com.senior.ordertown.baseline.service.ShipmentService;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;

/**
 * ArchUnit test (plain JUnit, no Spring context) that DOCUMENTS the tangle of the baseline instead of forbidding it.
 *
 * <p>Each test states a rule of the form "class X must not depend on class Y" (the kind of rule the modular app enforces) and
 * asserts that the rule IS VIOLATED in the baseline: {@code assertThrows(AssertionError.class, () -> rule.check(classes))}.
 * If someone "cleans up" the baseline, these tests fail, because the lab and the Coupling tool compare it with the modular
 * app. Two positive controls show that the rules can also pass, so the assertions are not vacuous, and a guard test makes
 * sure the production classes were really imported (a rule over an empty selection proves nothing).
 *
 * <p>Areas follow the class-name keywords of the Coupling tool: Catalog/Product, Inventory/Stock, Invoice/Billing,
 * Shipment/Fulfil, Order. UNVERIFIED (C-02): the ArchUnit 1.4.1 API names used here.
 */
class BaselineShapeTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.senior.ordertown.baseline");
    }

    private static ArchRule noDependency(String from, String to) {
        return ArchRuleDefinition.noClasses().that().haveSimpleName(from)
                .should().dependOnClassesThat().haveSimpleName(to)
                .as(from + " does not depend on " + to)
                .because("a modular design lets one area reach another only through a published API");
    }

    private static void assertDependencyExists(String from, String to) {
        assertThrows(AssertionError.class, () -> noDependency(from, to).check(production),
                "the baseline should contain the dependency " + from + " -> " + to);
    }

    @Test
    void productionClassesWereImported() {
        // a rule over an empty class set proves nothing: guard against a wrong package or a wrong build layout
        assertTrue(production.size() > 30, "production classes imported: " + production.size());
        assertEquals("OrderService", production.get(OrderService.class).getSimpleName());
        assertEquals("BillingService", production.get(BillingService.class).getSimpleName());
        assertEquals("ShipmentService", production.get(ShipmentService.class).getSimpleName());
        assertEquals("InventoryService", production.get(InventoryService.class).getSimpleName());
        assertEquals("InventoryRepository", production.get(InventoryRepository.class).getSimpleName());
        assertEquals("OrderLineRecord", production.get(OrderLineRecord.class).getSimpleName());
    }

    @Test
    void orderServiceUsesTheRepositoriesOfFourOtherAreasDirectly() {
        assertDependencyExists("OrderService", "ProductRepository");
        assertDependencyExists("OrderService", "InventoryRepository");
        assertDependencyExists("OrderService", "InvoiceRepository");
        assertDependencyExists("OrderService", "ShipmentRepository");
    }

    @Test
    void otherServicesReachIntoRepositoriesAndModelsOfForeignAreas() {
        // BillingService reaches the order area through OrderService (the @Lazy setter) and holds the shared OrderRecord;
        // it does NOT import OrderRepository (a rule on that pair would pass, so asserting it would fail)
        assertDependencyExists("BillingService", "OrderService");
        assertDependencyExists("BillingService", "OrderRecord");
        assertDependencyExists("ShipmentService", "OrderRepository");
        assertDependencyExists("ShipmentService", "InventoryRepository");
        assertDependencyExists("InventoryService", "OrderRepository");
        // the inventory STORE depends on the ORDER area's model class
        assertDependencyExists("InventoryRepository", "OrderLineRecord");
    }

    @Test
    void orderAndBillingDependOnEachOther() {
        assertDependencyExists("OrderService", "BillingService");
        assertDependencyExists("BillingService", "OrderService");
    }

    @Test
    void orderAndShipmentDependOnEachOther() {
        assertDependencyExists("OrderService", "ShipmentService");
        assertDependencyExists("ShipmentService", "OrderRepository");
    }

    @Test
    void orderAndInventoryDependOnEachOther() {
        assertDependencyExists("OrderService", "InventoryRepository");
        assertDependencyExists("InventoryService", "OrderRepository");
    }

    @Test
    void theTechnicalPackagesFormACycle() {
        ArchRule rule = SlicesRuleDefinition.slices().matching("com.senior.ordertown.baseline.(*)..")
                .should().beFreeOfCycles()
                .as("the packages of the baseline are free of cycles")
                .because("the modular app enforces exactly this for its top-level slices");

        assertThrows(AssertionError.class, () -> rule.check(production),
                "the baseline packages (config, service, repository, model, controller) should contain a cycle");
    }

    @Test
    void positiveControlsShowThatTheRulesCanPass() {
        // CatalogService only talks to its own area, so the same kind of rule holds for it
        noDependency("CatalogService", "OrderService").check(production);
        noDependency("CatalogService", "InventoryRepository").check(production);
        // the product store depends on no other area's repository
        noDependency("ProductRepository", "OrderRepository").check(production);
        noDependency("ProductRepository", "InventoryRepository").check(production);
    }
}
