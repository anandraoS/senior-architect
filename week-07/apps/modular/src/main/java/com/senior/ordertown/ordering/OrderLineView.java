package com.senior.ordertown.ordering;

/**
 * Module API (ordering): one priced line of an order.
 *
 * <p>Role: published type of the {@code ordering} module.
 *
 * @param productId      the product id
 * @param quantity       the ordered quantity, 1..100
 * @param unitPriceMinor the unit price at the time of ordering, minor units
 * @param lineTotalMinor {@code quantity * unitPriceMinor}
 */
public record OrderLineView(String productId, int quantity, long unitPriceMinor, long lineTotalMinor) {
}
