package com.senior.ordertown.baseline.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.TangleFixture;
import com.senior.ordertown.baseline.config.ApiException;
import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;

/**
 * Plain test (no Spring context) of {@link InventoryService}.
 *
 * <p>HONEST NOTE: the service reads the {@code OrderRepository} of another area, so its recomputation needs stored
 * {@code OrderRecord}s (built by hand here); the stock listing alone could be tested with the inventory repository only.
 */
class InventoryServicePlainTest {

    private final TangleFixture world = new TangleFixture();

    private void store(String id, OrderStatus status, int quantityOfP1) {
        world.orderRepository.save(new OrderRecord(id, "C-100", status, TangleFixture.lines("P1", quantityOfP1),
                25000L * quantityOfP1, "2026-01-15T10:00:00Z"));
    }

    @Test
    void reservedCountsConfirmedAndInvoicedOrdersAndShippedCountsOnlyShippedOrders() {
        store("ORD-000001", OrderStatus.CONFIRMED, 1);
        store("ORD-000002", OrderStatus.INVOICED, 2);
        store("ORD-000003", OrderStatus.SHIPPED, 4);
        store("ORD-000004", OrderStatus.CANCELLED, 8);

        assertEquals(3, world.inventoryService.reservedAccordingToOrders("P1"));
        assertEquals(4, world.inventoryService.shippedAccordingToOrders("P1"));
        assertEquals(0, world.inventoryService.reservedAccordingToOrders("P2"));
    }

    @Test
    void stockIsListedByProductIdAndAnUnknownProductIsNotFound() {
        List<InventoryRecord> all = world.inventoryService.listStock();

        assertEquals(2, all.size());
        assertEquals("P1", all.get(0).getProductId());
        assertEquals("P2", all.get(1).getProductId());
        ApiException e = assertThrows(ApiException.class, () -> world.inventoryService.getStock("P9"));
        assertEquals(404, e.status());
        assertEquals("product_not_found", e.code());
    }
}
