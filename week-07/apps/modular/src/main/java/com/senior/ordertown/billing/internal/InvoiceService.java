package com.senior.ordertown.billing.internal;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.senior.ordertown.billing.BillingApi;
import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.shared.OrderConfirmed;

/**
 * Module internal (billing): the business rule of the module and the implementation of its public {@link BillingApi}.
 * The rule: one {@code OrderConfirmed} event produces at most one invoice, whatever is delivered, however often.
 *
 * <p>Money is {@code long} minor units; the tax is 18 percent of the subtotal, rounded half up with integer arithmetic
 * ({@code (subtotal * 18 + 50) / 100}). The issue time comes from the injected {@link Clock} so tests can pin it.
 */
@Service
public class InvoiceService implements BillingApi {

    /** Currency of every invoice (the shop sells in rupees only). */
    static final String CURRENCY = "INR";

    private final InMemoryInvoiceStore store;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param store the module-private state
     * @param clock the injected clock (never {@code Instant.now()} directly)
     */
    public InvoiceService(InMemoryInvoiceStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    /**
     * Tax of a subtotal: 18 percent, rounded half up, integer arithmetic only.
     *
     * @param subtotalMinor the subtotal in minor units, not negative
     * @return the tax in minor units
     * @throws IllegalArgumentException when the subtotal is negative
     */
    public static long taxOf(long subtotalMinor) {
        if (subtotalMinor < 0) {
            throw new IllegalArgumentException("subtotal must not be negative");
        }
        return Math.addExact(Math.multiplyExact(subtotalMinor, 18L), 50L) / 100L;
    }

    /**
     * Reacts to one {@code OrderConfirmed} delivery. The invoice is issued unless the event id was already processed, the
     * order already has an invoice, or the order was cancelled; every one of those three cases is counted as an ignored
     * delivery and returns empty.
     *
     * @param eventId   the envelope event id (the idempotency key)
     * @param confirmed the event payload
     * @return the new invoice, or empty when nothing was issued
     */
    public synchronized Optional<InvoiceView> issueFor(String eventId, OrderConfirmed confirmed) {
        if (!store.markProcessed(eventId)) {
            store.countIgnored();
            return Optional.empty();
        }
        String orderId = confirmed.orderId();
        if (store.isCancelled(orderId) || store.findByOrder(orderId).isPresent()) {
            store.countIgnored();
            return Optional.empty();
        }
        long subtotal = confirmed.subtotalMinor();
        long tax = taxOf(subtotal);
        InvoiceView invoice = new InvoiceView(
                store.nextInvoiceId(),
                orderId,
                subtotal,
                tax,
                Math.addExact(subtotal, tax),
                CURRENCY,
                DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS)));
        store.save(invoice);
        return Optional.of(invoice);
    }

    /**
     * Reacts to one {@code OrderCancelled} delivery: remembers the order so a late confirmation is ignored.
     *
     * @param eventId the envelope event id
     * @param orderId the cancelled order
     */
    public synchronized void orderCancelled(String eventId, String orderId) {
        if (!store.markProcessed(eventId)) {
            store.countIgnored();
            return;
        }
        store.markCancelled(orderId);
    }

    @Override
    public Optional<InvoiceView> findByOrder(String orderId) {
        return store.findByOrder(orderId);
    }

    @Override
    public List<InvoiceView> list() {
        return store.list();
    }

    @Override
    public long duplicateEventsIgnored() {
        return store.ignoredCount();
    }
}
