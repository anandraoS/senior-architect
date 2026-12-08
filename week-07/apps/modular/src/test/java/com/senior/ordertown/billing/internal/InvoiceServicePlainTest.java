package com.senior.ordertown.billing.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit tests (no Spring) of the billing rule: the tax table, one invoice per order whatever is delivered, the
 * three ignore cases and the injected clock.
 */
class InvoiceServicePlainTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-15T10:00:00.789Z"), ZoneOffset.UTC);

    private final InMemoryInvoiceStore store = new InMemoryInvoiceStore();
    private final InvoiceService service = new InvoiceService(store, CLOCK);

    private static OrderConfirmed confirmed(String orderId, long subtotal) {
        return new OrderConfirmed(orderId, "C-100", List.of(new StockLine("P1", 2)), subtotal);
    }

    @Test
    void taxRoundsHalfUpWithIntegerArithmetic() {
        long[][] table = {
            {0, 0}, {1, 0}, {2, 0}, {3, 1}, {5, 1}, {8, 1}, {9, 2}, {14, 3}, {25, 5}, {50, 9}, {75, 14}, {100, 18},
            {25000, 4500}, {50000, 9000}, {119999, 21600}, {120000, 21600}
        };
        for (long[] row : table) {
            assertEquals(row[1], InvoiceService.taxOf(row[0]), "tax of subtotal " + row[0]);
        }
    }

    @Test
    void negativeSubtotalIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> InvoiceService.taxOf(-1));
    }

    @Test
    void overflowingSubtotalFailsLoudlyInsteadOfWrapping() {
        assertThrows(ArithmeticException.class, () -> InvoiceService.taxOf(Long.MAX_VALUE));
    }

    @Test
    void standardOrderGivesTheFixtureInvoice() {
        InvoiceView invoice = service.issueFor("EVT-000001", confirmed("ORD-000001", 50000)).orElseThrow();
        assertEquals("INV-000001", invoice.invoiceId());
        assertEquals("ORD-000001", invoice.orderId());
        assertEquals(50000, invoice.subtotalMinor());
        assertEquals(9000, invoice.taxMinor());
        assertEquals(59000, invoice.totalMinor());
        assertEquals("INR", invoice.currency());
    }

    @Test
    void issuedAtComesFromTheInjectedClockTruncatedToSeconds() {
        InvoiceView invoice = service.issueFor("EVT-000001", confirmed("ORD-000001", 100)).orElseThrow();
        assertEquals("2026-01-15T10:00:00Z", invoice.issuedAt());
    }

    @Test
    void secondOrderGetsTheNextInvoiceId() {
        service.issueFor("EVT-000001", confirmed("ORD-000001", 100));
        InvoiceView second = service.issueFor("EVT-000003", confirmed("ORD-000002", 200)).orElseThrow();
        assertEquals("INV-000002", second.invoiceId());
    }

    @Test
    void repeatedEventIdIssuesNothingAndIsCounted() {
        service.issueFor("EVT-000001", confirmed("ORD-000001", 50000));
        Optional<InvoiceView> again = service.issueFor("EVT-000001", confirmed("ORD-000001", 50000));
        assertTrue(again.isEmpty());
        assertEquals(1, service.list().size());
        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void orderWithAnInvoiceGetsNoSecondOneForANewEventId() {
        InvoiceView first = service.issueFor("EVT-000001", confirmed("ORD-000001", 50000)).orElseThrow();
        Optional<InvoiceView> second = service.issueFor("EVT-000009", confirmed("ORD-000001", 99999));
        assertTrue(second.isEmpty());
        assertEquals(first, service.findByOrder("ORD-000001").orElseThrow());
        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void cancelledOrderGetsNoInvoiceAndBurnsNoInvoiceId() {
        service.orderCancelled("EVT-000002", "ORD-000001");
        Optional<InvoiceView> late = service.issueFor("EVT-000001", confirmed("ORD-000001", 50000));
        assertTrue(late.isEmpty());
        assertTrue(service.findByOrder("ORD-000001").isEmpty());
        assertEquals(1, service.duplicateEventsIgnored());
        assertEquals("INV-000001", service.issueFor("EVT-000005", confirmed("ORD-000002", 1)).orElseThrow().invoiceId());
    }

    @Test
    void cancellationOfAnInvoicedOrderKeepsTheInvoice() {
        service.issueFor("EVT-000001", confirmed("ORD-000001", 50000));
        service.orderCancelled("EVT-000002", "ORD-000001");
        assertEquals(1, service.list().size());
    }

    @Test
    void repeatedCancellationEventIsCounted() {
        service.orderCancelled("EVT-000002", "ORD-000001");
        service.orderCancelled("EVT-000002", "ORD-000001");
        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void queriesDelegateToTheStoreAndStartEmpty() {
        assertTrue(service.list().isEmpty());
        assertTrue(service.findByOrder("ORD-000001").isEmpty());
        assertEquals(0, service.duplicateEventsIgnored());
        service.issueFor("EVT-000001", confirmed("ORD-000001", 50000));
        assertEquals(1, service.list().size());
        assertEquals("INV-000001", service.findByOrder("ORD-000001").orElseThrow().invoiceId());
    }

    @Test
    void afterAStoreResetTheSameEventIsProcessedAgain() {
        service.issueFor("EVT-000001", confirmed("ORD-000001", 50000));
        store.reset();
        InvoiceView again = service.issueFor("EVT-000001", confirmed("ORD-000001", 50000)).orElseThrow();
        assertEquals("INV-000001", again.invoiceId());
        assertEquals(0, service.duplicateEventsIgnored());
    }
}
