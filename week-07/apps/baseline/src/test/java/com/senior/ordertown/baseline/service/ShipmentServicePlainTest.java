package com.senior.ordertown.baseline.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.TangleFixture;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.config.InjectedFailureException;
import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;
import com.senior.ordertown.baseline.model.ShipmentRecord;

/**
 * Plain test (no Spring context) of {@link ShipmentService}.
 *
 * <p>HONEST NOTE: {@code ship} changes stock and order state itself, so even this "single service" test has to prepare a
 * reservation in the inventory repository and a stored order in the order repository through {@link TangleFixture}; the
 * shipment service cannot be tested without two other areas' stores.
 */
class ShipmentServicePlainTest {

    private final TangleFixture world = new TangleFixture();

    private OrderRecord reservedInvoicedOrder() {
        OrderRecord order = new OrderRecord("ORD-000001", "C-100", OrderStatus.INVOICED,
                TangleFixture.lines("P1", 2), 50000L, "2026-01-15T10:00:00Z");
        world.inventoryRepository.reserveAll(order.getLines());
        world.orderRepository.save(order);
        return order;
    }

    @Test
    void shippingStoresTheShipmentCommitsStockAndSetsShipped() {
        OrderRecord order = reservedInvoicedOrder();

        ShipmentRecord shipment = world.shipmentService.ship(order);

        assertEquals("SHP-000001", shipment.getShipmentId());
        assertEquals("TRK-000001", shipment.getTrackingCode());
        assertEquals("SIMPOST", shipment.getCarrier());
        assertEquals("SHIPPED", shipment.getStatus());
        assertEquals("2026-01-15T10:00:00Z", shipment.getShippedAt());
        InventoryRecord p1 = world.inventoryRepository.find("P1");
        assertEquals(3, p1.getOnHand());
        assertEquals(0, p1.getReserved());
        assertEquals(OrderStatus.SHIPPED, order.getStatus());
    }

    @Test
    void anArmedFulfilmentFailureThrowsBeforeAnyShipmentOrStockChange() {
        OrderRecord order = reservedInvoicedOrder();
        world.failures.arm(FailureSwitch.FULFILMENT);

        assertThrows(InjectedFailureException.class, () -> world.shipmentService.ship(order));

        assertNull(world.shipmentRepository.findByOrder("ORD-000001"));
        assertEquals(5, world.inventoryRepository.find("P1").getOnHand());
        assertEquals(2, world.inventoryRepository.find("P1").getReserved());
        assertEquals(OrderStatus.INVOICED, order.getStatus());
    }
}
