package com.senior.ordertown.ordering;

import java.util.List;
import java.util.Optional;

/**
 * Module API (ordering): placing, reading and cancelling orders.
 *
 * <p>Role: published interface of the {@code ordering} module. The platform (lab and consistency report) and the web
 * layer use it; other business modules never call it, they learn about orders through domain events only.
 */
public interface OrderingApi {

    /**
     * Places an order: validates the lines ({@code invalid_lines}, then {@code invalid_quantity}), prices them through
     * the catalog API, reserves stock through the inventory API, stores the order as {@code CONFIRMED} and publishes
     * {@code OrderConfirmed}.
     *
     * @param command the order to place
     * @return the CURRENT view of the order, read after the synchronous event delivery finished (so normally
     *         {@code SHIPPED}, or an earlier state when a downstream subscriber failed)
     * @throws com.senior.ordertown.shared.DomainException for {@code invalid_lines}, {@code invalid_quantity},
     *         {@code product_not_found} and {@code insufficient_stock}
     */
    OrderView place(PlaceOrderCommand command);

    /**
     * One order.
     *
     * @param orderId the order id
     * @return the order, or empty when unknown
     */
    Optional<OrderView> find(String orderId);

    /**
     * All orders.
     *
     * @return the orders ordered by order id
     */
    List<OrderView> list();

    /**
     * Cancels a {@code CONFIRMED} order and publishes {@code OrderCancelled} (with the lines, so inventory can release).
     *
     * @param orderId the order id
     * @return the CURRENT view after delivery ({@code CANCELLED})
     * @throws com.senior.ordertown.shared.DomainException {@code NOT_FOUND order_not_found}, or
     *         {@code CONFLICT invalid_transition} when the order is not {@code CONFIRMED}
     */
    OrderView cancel(String orderId);

    /**
     * Number of events the ordering module ignored (duplicates and events that would be an invalid transition).
     *
     * @return the counter (reset by a lab reset)
     */
    long duplicateEventsIgnored();
}
