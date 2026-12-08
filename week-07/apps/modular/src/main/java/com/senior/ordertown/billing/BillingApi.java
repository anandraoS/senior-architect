package com.senior.ordertown.billing;

import java.util.List;
import java.util.Optional;

/**
 * Module API of {@code billing}: the queries other code (the platform's lab and consistency report, and the module's own
 * controller) may ask. There is deliberately no command here: invoices are created only as the reaction to the
 * {@code OrderConfirmed} domain event, never by a direct call from another module.
 */
public interface BillingApi {

    /**
     * Finds the invoice of one order.
     *
     * @param orderId the order id
     * @return the invoice, or empty when none was issued
     */
    Optional<InvoiceView> findByOrder(String orderId);

    /**
     * All invoices ordered by invoice id.
     *
     * @return an immutable snapshot
     */
    List<InvoiceView> list();

    /**
     * How many deliveries billing ignored: a repeated event id, an order that already has an invoice, or a cancelled order.
     *
     * @return the counter since the last reset
     */
    long duplicateEventsIgnored();
}
