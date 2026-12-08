package com.senior.ordertown.shared;

import java.util.List;

/**
 * Shared kernel event: stock is reserved and the order is stored as {@code CONFIRMED}. Billing reacts by issuing the
 * invoice; fulfilment remembers the lines for the later shipment.
 *
 * @param orderId       the order id
 * @param customerId    the customer id
 * @param lines         the ordered lines (copied, immutable)
 * @param subtotalMinor the order total in minor units, before tax
 */
public record OrderConfirmed(String orderId, String customerId, List<StockLine> lines, long subtotalMinor)
        implements DomainEvent {

    /** Copies the lines so an event that sits in the event log can never change. */
    public OrderConfirmed {
        lines = List.copyOf(lines);
    }
}
