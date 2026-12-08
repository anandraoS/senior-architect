package com.senior.phonerush.domain;

/** A sellable product with its current availability. Amounts are simulated, in minor units of {@code currency}. */
public record Product(String sku, String name, long priceMinor, String currency, int available) {
}
