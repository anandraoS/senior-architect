package com.senior.ordertown.shared;

/**
 * Shared kernel event: billing issued the invoice of an order. Ordering moves the order to {@code INVOICED};
 * fulfilment ships.
 *
 * @param orderId    the order id
 * @param invoiceId  the invoice id
 * @param totalMinor the invoice total in minor units, including tax
 */
public record InvoiceIssued(String orderId, String invoiceId, long totalMinor) implements DomainEvent {
}
