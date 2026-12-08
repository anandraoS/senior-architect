package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.model.InvoiceRecord;

/**
 * Repository (area billing): the in-memory invoices ordered by invoice id, and the {@code INV-} id sequence.
 *
 * <p>BASELINE FLAW: {@code OrderService.place} calls this repository directly to ask "was this order already billed?" and
 * {@code BillingService} writes to it, so the idempotency rule lives in the wrong area. The modular app keeps the
 * processed-event set and the one-invoice-per-order rule inside {@code billing.internal}.
 */
@Component
public class InvoiceRepository {

    private final Map<String, InvoiceRecord> invoices = new TreeMap<>();
    private int sequence;

    /** Restores the empty state and restarts the id sequence (lab reset). */
    public synchronized void reset() {
        invoices.clear();
        sequence = 0;
    }

    /** The next invoice id, {@code INV-000001} and so on. */
    public synchronized String nextId() {
        sequence++;
        return String.format("INV-%06d", sequence);
    }

    /** Stores an invoice. */
    public synchronized void save(InvoiceRecord invoice) {
        invoices.put(invoice.getInvoiceId(), invoice);
    }

    /** The first invoice of an order or null. */
    public synchronized InvoiceRecord findByOrder(String orderId) {
        for (InvoiceRecord invoice : invoices.values()) {
            if (invoice.getOrderId().equals(orderId)) {
                return invoice;
            }
        }
        return null;
    }

    /** All invoices ordered by invoice id; the records are the live objects. */
    public synchronized List<InvoiceRecord> findAll() {
        return new ArrayList<>(invoices.values());
    }
}
