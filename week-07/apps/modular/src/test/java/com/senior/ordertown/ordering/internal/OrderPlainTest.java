package com.senior.ordertown.ordering.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit test (no Spring) of the {@link Order} aggregate: invariants at creation and the guarded status changes.
 */
class OrderPlainTest {

    private static final String CREATED = "2026-01-01T00:00:00Z";

    private static Order standard() {
        return Order.confirmed("ORD-000001", "C-100", List.of(Order.line("P1", 2, 25_000L)), CREATED);
    }

    @Test
    void lineMultipliesExactly() {
        OrderLineView line = Order.line("P1", 2, 25_000L);
        assertEquals(new OrderLineView("P1", 2, 25_000L, 50_000L), line);
    }

    @Test
    void newOrderIsConfirmedAndTotalIsTheSumOfLineTotals() {
        Order order = Order.confirmed("ORD-000007", "C-100",
                List.of(Order.line("P1", 2, 25_000L), Order.line("P2", 1, 120_000L)), CREATED);
        assertEquals(OrderStatus.CONFIRMED, order.status());
        assertEquals(170_000L, order.totalMinor());
        OrderView view = order.toView();
        assertEquals("ORD-000007", view.orderId());
        assertEquals("C-100", view.customerId());
        assertEquals("CONFIRMED", view.status());
        assertEquals(170_000L, view.totalMinor());
        assertEquals(CREATED, view.createdAt());
        assertEquals(2, view.lines().size());
    }

    @Test
    void orderWithoutLinesIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Order.confirmed("ORD-000001", "C-100", List.of(), CREATED));
    }

    @Test
    void lineWithQuantityBelowOneIsRejected() {
        OrderLineView zero = new OrderLineView("P1", 0, 25_000L, 0L);
        assertThrows(IllegalArgumentException.class, () -> Order.confirmed("ORD-000001", "C-100", List.of(zero), CREATED));
    }

    @Test
    void lineWithInconsistentTotalIsRejected() {
        OrderLineView wrong = new OrderLineView("P1", 2, 25_000L, 49_999L);
        assertThrows(IllegalArgumentException.class, () -> Order.confirmed("ORD-000001", "C-100", List.of(wrong), CREATED));
    }

    @Test
    void validMoveChangesStatusAndInvalidMoveDoesNot() {
        Order order = standard();
        assertTrue(order.moveTo(OrderStatus.INVOICED));
        assertEquals(OrderStatus.INVOICED, order.status());
        assertFalse(order.moveTo(OrderStatus.CONFIRMED), "never backwards");
        assertFalse(order.moveTo(OrderStatus.CANCELLED), "INVOICED cannot be cancelled");
        assertEquals(OrderStatus.INVOICED, order.status());
        assertTrue(order.moveTo(OrderStatus.SHIPPED));
        assertFalse(order.moveTo(OrderStatus.INVOICED));
        assertEquals("SHIPPED", order.toView().status());
    }

    @Test
    void cancelledOrderStaysCancelled() {
        Order order = standard();
        assertTrue(order.moveTo(OrderStatus.CANCELLED));
        assertFalse(order.moveTo(OrderStatus.INVOICED));
        assertFalse(order.moveTo(OrderStatus.SHIPPED));
        assertEquals(OrderStatus.CANCELLED, order.status());
    }

    @Test
    void stockLinesMirrorTheOrderLines() {
        Order order = Order.confirmed("ORD-000001", "C-100",
                List.of(Order.line("P1", 2, 25_000L), Order.line("P2", 1, 120_000L)), CREATED);
        assertEquals(List.of(new StockLine("P1", 2), new StockLine("P2", 1)), order.stockLines());
    }

    @Test
    void viewIsASnapshotThatDoesNotFollowLaterChanges() {
        Order order = standard();
        OrderView before = order.toView();
        order.moveTo(OrderStatus.INVOICED);
        assertEquals("CONFIRMED", before.status());
        assertEquals("INVOICED", order.toView().status());
    }
}
