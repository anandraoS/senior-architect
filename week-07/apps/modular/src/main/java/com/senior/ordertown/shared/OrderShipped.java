package com.senior.ordertown.shared;

import java.util.List;

/**
 * Shared kernel event: fulfilment created the shipment of an order. Ordering moves the order to {@code SHIPPED};
 * inventory commits the reservation (on hand and reserved both go down).
 *
 * @param orderId      the order id
 * @param shipmentId   the shipment id
 * @param trackingCode the tracking code
 * @param lines        the shipped lines (copied, immutable)
 */
public record OrderShipped(String orderId, String shipmentId, String trackingCode, List<StockLine> lines)
        implements DomainEvent {

    /** Copies the lines so an event that sits in the event log can never change. */
    public OrderShipped {
        lines = List.copyOf(lines);
    }
}
