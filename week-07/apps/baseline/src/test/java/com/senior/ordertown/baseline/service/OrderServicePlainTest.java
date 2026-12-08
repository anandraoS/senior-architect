package com.senior.ordertown.baseline.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.TangleFixture;
import com.senior.ordertown.baseline.config.ApiException;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.model.OrderLineRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;

/**
 * Plain test (no Spring context) of {@link OrderService} inside the hand-wired {@link TangleFixture}.
 *
 * <p>HONEST NOTE: this is NOT an isolated unit test. {@code OrderService} cannot be built without the real
 * {@code BillingService}, {@code ShipmentService} and four other areas' repositories, and the billing service needs the
 * order service back, so each test exercises the whole chain. The tangle makes isolation impossible; that is the lesson.
 */
class OrderServicePlainTest {

    private final TangleFixture world = new TangleFixture();

    private ApiException rejected(List<OrderLineRecord> lines) {
        return assertThrows(ApiException.class, () -> world.orderService.place("C-100", lines));
    }

    private void assertCode(int status, String code, ApiException e) {
        assertEquals(status, e.status());
        assertEquals(code, e.code());
    }

    @Test
    void standardOrderRunsTheWholeChainAndEndsShipped() {
        OrderRecord order = world.orderService.place("C-100", TangleFixture.lines("P1", 2));

        assertEquals("ORD-000001", order.getOrderId());
        assertEquals(OrderStatus.SHIPPED, order.getStatus());
        assertEquals(50000L, order.getTotalMinor());
        assertEquals(25000L, order.getLines().get(0).getUnitPriceMinor());
        assertEquals(50000L, order.getLines().get(0).getLineTotalMinor());
        assertEquals(59000L, world.invoiceRepository.findByOrder("ORD-000001").getTotalMinor());
        assertEquals("SHP-000001", world.shipmentRepository.findByOrder("ORD-000001").getShipmentId());
        InventoryRecord p1 = world.inventoryRepository.find("P1");
        assertEquals(3, p1.getOnHand());
        assertEquals(0, p1.getReserved());
        assertEquals(3, p1.available());
    }

    @Test
    void lineValidationComesBeforeQuantityValidationAndBeforeProductLookup() {
        assertCode(422, "invalid_lines", rejected(TangleFixture.lines()));
        assertCode(422, "invalid_lines",
                rejected(TangleFixture.lines("P1", 1, "P2", 1, "P1", 1, "P2", 1, "P1", 1, "P2", 1)));
        // the same product twice wins over a bad quantity
        assertCode(422, "invalid_lines", rejected(TangleFixture.lines("P1", 0, "P1", 1)));
        assertCode(422, "invalid_quantity", rejected(TangleFixture.lines("P1", 0)));
        assertCode(422, "invalid_quantity", rejected(TangleFixture.lines("P1", 101)));
        // a bad quantity wins over an unknown product
        assertCode(422, "invalid_quantity", rejected(TangleFixture.lines("P9", 0)));
        assertEquals(0, world.orderRepository.findAll().size());
    }

    @Test
    void unknownProductIsJudgedBeforeStockAndInLineOrder() {
        // line 1 would be insufficient (P2 has 1 unit), line 2 is unknown: the unknown product decides
        assertCode(404, "product_not_found", rejected(TangleFixture.lines("P2", 5, "P9", 1)));
        assertEquals(0, world.inventoryRepository.find("P2").getReserved());
    }

    @Test
    void insufficientStockReservesNothingAcrossLines() {
        // line 1 fits (P1 2 of 5), line 2 does not (P2 2 of 1): all or nothing
        assertCode(422, "insufficient_stock", rejected(TangleFixture.lines("P1", 2, "P2", 2)));
        assertEquals(0, world.inventoryRepository.find("P1").getReserved());
        assertEquals(0, world.inventoryRepository.find("P2").getReserved());
        assertNull(world.orderRepository.find("ORD-000001"));
    }

    @Test
    void billingFailureLeavesTheHalfAppliedOrderAndCancelHealsIt() {
        world.failures.arm(FailureSwitch.BILLING);

        ApiException failure = rejected(TangleFixture.lines("P1", 2));

        assertCode(500, "order_failed", failure);
        OrderRecord stuck = world.orderRepository.find("ORD-000001");
        assertNotNull(stuck);
        assertEquals(OrderStatus.CONFIRMED, stuck.getStatus());
        assertEquals(2, world.inventoryRepository.find("P1").getReserved());
        assertNull(world.invoiceRepository.findByOrder("ORD-000001"));

        world.failures.arm(FailureSwitch.NONE);
        OrderRecord cancelled = world.orderService.cancel("ORD-000001");
        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        assertEquals(0, world.inventoryRepository.find("P1").getReserved());
        assertEquals(5, world.inventoryRepository.find("P1").getOnHand());
    }

    @Test
    void fulfilmentFailureLeavesAnInvoicedOrderThatCannotBeCancelled() {
        world.failures.arm(FailureSwitch.FULFILMENT);

        assertCode(500, "order_failed", rejected(TangleFixture.lines("P1", 2)));

        assertEquals(OrderStatus.INVOICED, world.orderRepository.find("ORD-000001").getStatus());
        assertNotNull(world.invoiceRepository.findByOrder("ORD-000001"));
        assertNull(world.shipmentRepository.findByOrder("ORD-000001"));
        assertEquals(2, world.inventoryRepository.find("P1").getReserved());
        assertCode(409, "invalid_transition",
                assertThrows(ApiException.class, () -> world.orderService.cancel("ORD-000001")));
    }

    @Test
    void cancelRejectsShippedAndUnknownOrdersAndTwiceCancel() {
        world.orderService.place("C-100", TangleFixture.lines("P1", 1));
        assertCode(409, "invalid_transition",
                assertThrows(ApiException.class, () -> world.orderService.cancel("ORD-000001")));
        assertCode(404, "order_not_found",
                assertThrows(ApiException.class, () -> world.orderService.cancel("ORD-999999")));

        world.failures.arm(FailureSwitch.BILLING);
        assertCode(500, "order_failed", rejected(TangleFixture.lines("P1", 1)));
        world.failures.arm(FailureSwitch.NONE);
        world.orderService.cancel("ORD-000002");
        assertCode(409, "invalid_transition",
                assertThrows(ApiException.class, () -> world.orderService.cancel("ORD-000002")));
    }

    @Test
    void thePlacedOrderIsTheSharedLiveRecordOfTheRepository() {
        // BASELINE FLAW pinned: no copy is made anywhere, every area holds the same mutable object
        List<OrderLineRecord> requested = TangleFixture.lines("P1", 1);
        OrderRecord order = world.orderService.place("C-100", requested);

        assertSame(order, world.orderRepository.find(order.getOrderId()));
        assertSame(requested, order.getLines());
    }
}
