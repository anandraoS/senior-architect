package com.senior.ordertown.catalog.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.catalog.ProductView;
import com.senior.ordertown.shared.Fixture;

/**
 * Plain unit test (no Spring) of the catalog store.
 */
class InMemoryCatalogPlainTest {

    @Test
    void listsTheTwoFixtureProductsOrderedById() {
        InMemoryCatalog catalog = new InMemoryCatalog();
        assertEquals(List.of(new ProductView("P1", "Notebook", 25_000L), new ProductView("P2", "Desk Lamp", 120_000L)),
                catalog.list());
    }

    @Test
    void findsAKnownProductAndNotAnUnknownOrNullOne() {
        InMemoryCatalog catalog = new InMemoryCatalog();
        assertEquals(new ProductView("P2", "Desk Lamp", 120_000L), catalog.find("P2").orElseThrow());
        assertTrue(catalog.find("P3").isEmpty());
        assertTrue(catalog.find("p1").isEmpty(), "ids are case-sensitive");
        assertTrue(catalog.find("").isEmpty());
        assertTrue(catalog.find(null).isEmpty());
    }

    @Test
    void theListIsImmutableAndResetChangesNothing() {
        InMemoryCatalog catalog = new InMemoryCatalog();
        assertThrows(UnsupportedOperationException.class, () -> catalog.list().clear());
        catalog.reset();
        assertEquals(2, catalog.list().size());
    }

    @Test
    void catalogAndInventoryFixturesDescribeTheSameProducts() {
        InMemoryCatalog catalog = new InMemoryCatalog();
        assertEquals(List.copyOf(Fixture.INITIAL_STOCK.keySet()), catalog.list().stream().map(ProductView::id).toList());
    }
}
