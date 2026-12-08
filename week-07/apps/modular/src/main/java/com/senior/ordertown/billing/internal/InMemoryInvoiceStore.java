package com.senior.ordertown.billing.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (billing): the private in-memory state of the module. Data ownership is shown by exactly this: no other
 * module can reach these maps, and a lab reset clears everything a test could observe: the invoices, the invoice
 * sequence, the processed event ids (idempotent consumer), the cancelled orders and the ignored-event counter.
 *
 * <p>Every method is synchronized on the store, so the compound reads and writes of the service stay consistent even if
 * the bus lock were ever removed.
 */
@Component
public class InMemoryInvoiceStore implements Resettable {

    private final Map<String, InvoiceView> invoicesByOrder = new LinkedHashMap<>();
    private final Set<String> processedEvents = new HashSet<>();
    private final Set<String> cancelledOrders = new HashSet<>();
    private long sequence;
    private long ignored;

    /**
     * Allocates the next invoice id.
     *
     * @return {@code INV-} plus six digits, starting at {@code INV-000001}
     */
    public synchronized String nextInvoiceId() {
        sequence++;
        return String.format(java.util.Locale.ROOT, "INV-%06d", sequence);
    }

    /**
     * Records an event id as processed.
     *
     * @param eventId the envelope event id
     * @return true when the id was new, false when it had been processed before
     */
    public synchronized boolean markProcessed(String eventId) {
        return processedEvents.add(eventId);
    }

    /**
     * Stores an invoice, keyed by its order.
     *
     * @param invoice the invoice
     */
    public synchronized void save(InvoiceView invoice) {
        invoicesByOrder.put(invoice.orderId(), invoice);
    }

    /**
     * Finds the invoice of an order.
     *
     * @param orderId the order id
     * @return the invoice or empty
     */
    public synchronized Optional<InvoiceView> findByOrder(String orderId) {
        return Optional.ofNullable(invoicesByOrder.get(orderId));
    }

    /**
     * All invoices ordered by invoice id.
     *
     * @return an immutable snapshot
     */
    public synchronized List<InvoiceView> list() {
        List<InvoiceView> all = new ArrayList<>(invoicesByOrder.values());
        all.sort(Comparator.comparing(InvoiceView::invoiceId));
        return List.copyOf(all);
    }

    /**
     * Remembers that an order was cancelled, so a late {@code OrderConfirmed} will not produce an invoice.
     *
     * @param orderId the cancelled order
     */
    public synchronized void markCancelled(String orderId) {
        cancelledOrders.add(orderId);
    }

    /**
     * Tells whether the order was cancelled.
     *
     * @param orderId the order id
     * @return true when a cancellation was seen
     */
    public synchronized boolean isCancelled(String orderId) {
        return cancelledOrders.contains(orderId);
    }

    /** Counts one ignored delivery (duplicate, existing invoice or cancelled order). */
    public synchronized void countIgnored() {
        ignored++;
    }

    /**
     * The ignored-delivery counter.
     *
     * @return the number of ignored deliveries since the last reset
     */
    public synchronized long ignoredCount() {
        return ignored;
    }

    @Override
    public synchronized void reset() {
        invoicesByOrder.clear();
        processedEvents.clear();
        cancelledOrders.clear();
        sequence = 0;
        ignored = 0;
    }
}
