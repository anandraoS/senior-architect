package com.senior.ordertown.ordering.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Plain unit test (no Spring) of the order state machine's rule table: all 16 (from, to) pairs are pinned.
 */
class OrderStatusPlainTest {

    private static boolean allowed(OrderStatus from, OrderStatus to) {
        return (from == OrderStatus.CONFIRMED && (to == OrderStatus.INVOICED || to == OrderStatus.CANCELLED))
                || (from == OrderStatus.INVOICED && to == OrderStatus.SHIPPED);
    }

    @Test
    void transitionTableMatchesTheLifecycleForAllSixteenPairs() {
        int allowedCount = 0;
        for (OrderStatus from : OrderStatus.values()) {
            for (OrderStatus to : OrderStatus.values()) {
                assertEquals(allowed(from, to), from.canMoveTo(to), from + " -> " + to);
                if (from.canMoveTo(to)) {
                    allowedCount++;
                }
            }
        }
        assertEquals(3, allowedCount, "exactly three transitions exist");
    }

    @Test
    void confirmedMovesToInvoicedOrCancelledOnly() {
        Set<OrderStatus> targets = EnumSet.noneOf(OrderStatus.class);
        for (OrderStatus to : OrderStatus.values()) {
            if (OrderStatus.CONFIRMED.canMoveTo(to)) {
                targets.add(to);
            }
        }
        assertEquals(EnumSet.of(OrderStatus.INVOICED, OrderStatus.CANCELLED), targets);
    }

    @Test
    void invoicedMovesToShippedOnly() {
        assertTrue(OrderStatus.INVOICED.canMoveTo(OrderStatus.SHIPPED));
        assertFalse(OrderStatus.INVOICED.canMoveTo(OrderStatus.CANCELLED), "cancel is only allowed from CONFIRMED");
        assertFalse(OrderStatus.INVOICED.canMoveTo(OrderStatus.CONFIRMED), "never backwards");
    }

    @Test
    void terminalStatesHaveNoWayOut() {
        for (OrderStatus to : OrderStatus.values()) {
            assertFalse(OrderStatus.SHIPPED.canMoveTo(to), "SHIPPED -> " + to);
            assertFalse(OrderStatus.CANCELLED.canMoveTo(to), "CANCELLED -> " + to);
        }
        assertTrue(OrderStatus.SHIPPED.isTerminal());
        assertTrue(OrderStatus.CANCELLED.isTerminal());
        assertFalse(OrderStatus.CONFIRMED.isTerminal());
        assertFalse(OrderStatus.INVOICED.isTerminal());
    }

}
