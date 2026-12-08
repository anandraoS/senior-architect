package com.senior.ordertown.inventory;

import java.util.List;
import java.util.Optional;

import com.senior.ordertown.shared.StockLine;

/**
 * Module API (inventory): stock queries and the reservation call.
 *
 * <p>Role: published interface of the {@code inventory} module. The {@code ordering} module calls {@link #reserve}
 * synchronously (the second allowed synchronous module edge, because an order must be refused when stock is missing).
 * Committing a reservation on shipment and releasing it on cancellation are NOT part of this API: they happen when the
 * module's own subscriber consumes the domain events {@code OrderShipped} and {@code OrderCancelled}.
 */
public interface InventoryApi {

    /**
     * Stock of every product.
     *
     * @return the stock ordered by product id
     */
    List<StockView> stockAll();

    /**
     * Stock of one product.
     *
     * @param productId the product id
     * @return the stock, or empty for an unknown product
     */
    Optional<StockView> stock(String productId);

    /**
     * Reserves the lines for an order: ALL OR NOTHING, atomic, and idempotent per order id (a second call for the same
     * order id changes nothing).
     *
     * @param orderId the order the reservation belongs to
     * @param lines   the lines to reserve
     * @throws com.senior.ordertown.shared.DomainException {@code NOT_FOUND product_not_found} for the first unknown
     *         product, or {@code UNPROCESSABLE insufficient_stock} naming the first line that cannot be reserved
     */
    void reserve(String orderId, List<StockLine> lines);

    /**
     * Number of events this module ignored because they were duplicates or no longer applicable.
     *
     * @return the counter (reset by a lab reset)
     */
    long duplicateEventsIgnored();
}
