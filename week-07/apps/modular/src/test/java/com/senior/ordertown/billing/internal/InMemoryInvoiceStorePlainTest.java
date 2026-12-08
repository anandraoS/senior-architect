package com.senior.ordertown.billing.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.billing.InvoiceView;

/**
 * Plain unit tests (no Spring) of the billing module's private store: sequence, idempotency keys, ordering, snapshot
 * safety and the reset that a lab reset relies on.
 */
class InMemoryInvoiceStorePlainTest {

    private static InvoiceView invoice(String invoiceId, String orderId) {
        return new InvoiceView(invoiceId, orderId, 50000, 9000, 59000, "INR", "2026-01-15T10:00:00Z");
    }

    @Test
    void firstInvoiceIdIsOne() {
        assertEquals("INV-000001", new InMemoryInvoiceStore().nextInvoiceId());
    }

    @Test
    void invoiceIdsIncrementByOne() {
        InMemoryInvoiceStore store = new InMemoryInvoiceStore();
        store.nextInvoiceId();
        assertEquals("INV-000002", store.nextInvoiceId());
        assertEquals("INV-000003", store.nextInvoiceId());
    }

    @Test
    void markProcessedIsTrueOnceThenFalse() {
        InMemoryInvoiceStore store = new InMemoryInvoiceStore();
        assertTrue(store.markProcessed("EVT-000001"));
        assertFalse(store.markProcessed("EVT-000001"));
        assertTrue(store.markProcessed("EVT-000002"));
    }

    @Test
    void savedInvoiceIsFoundByOrder() {
        InMemoryInvoiceStore store = new InMemoryInvoiceStore();
        InvoiceView saved = invoice("INV-000001", "ORD-000001");
        store.save(saved);
        assertEquals(saved, store.findByOrder("ORD-000001").orElseThrow());
        assertTrue(store.findByOrder("ORD-000002").isEmpty());
    }

    @Test
    void listIsOrderedByInvoiceIdWhateverTheInsertionOrder() {
        InMemoryInvoiceStore store = new InMemoryInvoiceStore();
        store.save(invoice("INV-000002", "ORD-000002"));
        store.save(invoice("INV-000001", "ORD-000001"));
        List<InvoiceView> all = store.list();
        assertEquals("INV-000001", all.get(0).invoiceId());
        assertEquals("INV-000002", all.get(1).invoiceId());
    }

    @Test
    void listIsAnImmutableSnapshot() {
        InMemoryInvoiceStore store = new InMemoryInvoiceStore();
        store.save(invoice("INV-000001", "ORD-000001"));
        List<InvoiceView> snapshot = store.list();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(invoice("INV-000009", "ORD-000009")));
        store.save(invoice("INV-000002", "ORD-000002"));
        assertEquals(1, snapshot.size());
    }

    @Test
    void cancelledFlagIsPerOrder() {
        InMemoryInvoiceStore store = new InMemoryInvoiceStore();
        assertFalse(store.isCancelled("ORD-000001"));
        store.markCancelled("ORD-000001");
        assertTrue(store.isCancelled("ORD-000001"));
        assertFalse(store.isCancelled("ORD-000002"));
    }

    @Test
    void ignoredCounterCounts() {
        InMemoryInvoiceStore store = new InMemoryInvoiceStore();
        assertEquals(0, store.ignoredCount());
        store.countIgnored();
        store.countIgnored();
        assertEquals(2, store.ignoredCount());
    }

    @Test
    void resetClearsEverythingATestCouldObserve() {
        InMemoryInvoiceStore store = new InMemoryInvoiceStore();
        store.nextInvoiceId();
        store.save(invoice("INV-000001", "ORD-000001"));
        store.markProcessed("EVT-000001");
        store.markCancelled("ORD-000002");
        store.countIgnored();

        store.reset();

        assertTrue(store.list().isEmpty());
        assertEquals("INV-000001", store.nextInvoiceId());
        assertTrue(store.markProcessed("EVT-000001"));
        assertFalse(store.isCancelled("ORD-000002"));
        assertEquals(0, store.ignoredCount());
    }
}
