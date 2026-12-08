package com.senior.ordertown.baseline.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.TangleFixture;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.config.InjectedFailureException;
import com.senior.ordertown.baseline.model.InvoiceRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;

/**
 * Plain test (no Spring context) of {@link BillingService}.
 *
 * <p>HONEST NOTE: {@code issueInvoice} calls back into {@code OrderService.markInvoiced}, so the test needs the real order
 * service and its repositories through {@link TangleFixture}; the tax rule alone ({@code taxFor}) is a pure static method and
 * the only part that can be tested truly in isolation.
 */
class BillingServicePlainTest {

    private final TangleFixture world = new TangleFixture();

    private OrderRecord storedConfirmedOrder() {
        OrderRecord order = new OrderRecord("ORD-000001", "C-100", OrderStatus.CONFIRMED,
                TangleFixture.lines("P1", 2), 50000L, "2026-01-15T10:00:00Z");
        world.orderRepository.save(order);
        return order;
    }

    @Test
    void taxIsEighteenPercentRoundedHalfUp() {
        assertEquals(9000L, BillingService.taxFor(50000L));
        assertEquals(5L, BillingService.taxFor(25L));   // 4.5 rounds up
        assertEquals(1L, BillingService.taxFor(3L));    // 0.54 rounds up
        assertEquals(0L, BillingService.taxFor(2L));    // 0.36 rounds down
        assertEquals(0L, BillingService.taxFor(0L));
    }

    @Test
    void issuingAnInvoiceCallsBackAndMovesTheOrderToInvoiced() {
        OrderRecord order = storedConfirmedOrder();

        InvoiceRecord invoice = world.billingService.issueInvoice(order);

        assertEquals("INV-000001", invoice.getInvoiceId());
        assertEquals(50000L, invoice.getSubtotalMinor());
        assertEquals(9000L, invoice.getTaxMinor());
        assertEquals(59000L, invoice.getTotalMinor());
        assertEquals("INR", invoice.getCurrency());
        assertEquals("2026-01-15T10:00:00Z", invoice.getIssuedAt());
        assertEquals(OrderStatus.INVOICED, order.getStatus());
    }

    @Test
    void anArmedBillingFailureThrowsBeforeAnyInvoiceExistsAndLeavesTheOrderConfirmed() {
        OrderRecord order = storedConfirmedOrder();
        world.failures.arm(FailureSwitch.BILLING);

        assertThrows(InjectedFailureException.class, () -> world.billingService.issueInvoice(order));

        assertNull(world.invoiceRepository.findByOrder("ORD-000001"));
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
    }
}
