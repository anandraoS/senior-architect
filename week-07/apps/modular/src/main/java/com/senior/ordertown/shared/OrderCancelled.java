package com.senior.ordertown.shared;

import java.util.List;

/**
 * Shared kernel event: a {@code CONFIRMED} order was cancelled. Inventory releases the reservation; billing and
 * fulfilment remember the order as cancelled so that late events for it are ignored.
 *
 * @param orderId the order id
 * @param lines   the lines whose reservation is released (copied, immutable)
 */
public record OrderCancelled(String orderId, List<StockLine> lines) implements DomainEvent {

    /** Copies the lines so an event that sits in the event log can never change. */
    public OrderCancelled {
        lines = List.copyOf(lines);
    }
}
