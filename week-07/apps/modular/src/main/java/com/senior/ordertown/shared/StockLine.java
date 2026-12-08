package com.senior.ordertown.shared;

/**
 * Shared kernel (published language): a product and a quantity. Used by the ordering command, by the reservation call to
 * inventory and inside the domain events, so every module speaks about "a line of stock" the same way.
 *
 * @param productId the product id
 * @param quantity  the quantity (validated by the ordering module, 1..100)
 */
public record StockLine(String productId, int quantity) {
}
