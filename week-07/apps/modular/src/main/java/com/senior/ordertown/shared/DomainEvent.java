package com.senior.ordertown.shared;

/**
 * Shared kernel (published language): the closed set of domain events of OrderTown. The interface is sealed so that a
 * {@code switch} over it is exhaustive for the compiler; a subscriber that handles only some types ends its switch with
 * {@code default -> {}}. Adding a fifth event is a deliberate change to the kernel, visible to every module.
 */
public sealed interface DomainEvent permits OrderConfirmed, OrderCancelled, InvoiceIssued, OrderShipped {

    /**
     * Returns the order the event is about.
     *
     * @return the order id
     */
    String orderId();
}
