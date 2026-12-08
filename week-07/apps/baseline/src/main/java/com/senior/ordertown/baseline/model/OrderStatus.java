package com.senior.ordertown.baseline.model;

/**
 * Model (area order): the order lifecycle {@code CONFIRMED -> INVOICED -> SHIPPED} and {@code CONFIRMED -> CANCELLED}.
 *
 * <p>BASELINE FLAW: this enum carries no transition rule. The legal moves are scattered over {@code OrderService} (cancel,
 * mark invoiced), {@code BillingService} and {@code ShipmentService} (which set the status directly through the shared
 * {@link OrderRecord}). The modular app has {@code OrderStatus.canMoveTo} and a single aggregate that applies it.
 */
public enum OrderStatus {
    /** Stock reserved, the order stored. */
    CONFIRMED,
    /** The invoice was issued. */
    INVOICED,
    /** The shipment was created and the stock committed. */
    SHIPPED,
    /** Cancelled while CONFIRMED; the stock was released. */
    CANCELLED
}
