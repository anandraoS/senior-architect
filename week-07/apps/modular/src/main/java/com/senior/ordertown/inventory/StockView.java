package com.senior.ordertown.inventory;

/**
 * Module API (inventory): the read model of the stock of one product.
 *
 * <p>Role: published type of the {@code inventory} module. Invariants kept by the implementation:
 * {@code onHand >= 0}, {@code reserved >= 0}, {@code reserved <= onHand} and {@code available = onHand - reserved}.
 *
 * @param productId the product id
 * @param onHand    units physically in stock (reduced when a shipment commits a reservation)
 * @param reserved  units held for orders that are not shipped or cancelled yet
 * @param available units that a new order may still reserve
 */
public record StockView(String productId, int onHand, int reserved, int available) {
}
