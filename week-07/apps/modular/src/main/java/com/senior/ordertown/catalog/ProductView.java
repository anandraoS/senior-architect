package com.senior.ordertown.catalog;

/**
 * Module API (catalog): the read model of one product that other modules are allowed to see.
 *
 * <p>Role: published type of the {@code catalog} module. It is an immutable record without framework annotations; the
 * currency is not part of it because the whole shop sells in one currency (the shared kernel's {@code Fixture.CURRENCY}).
 *
 * @param id         the product id, matching {@code ^[A-Za-z0-9-]{1,32}$}
 * @param name       the display name
 * @param priceMinor the unit price in minor units (never a {@code double})
 */
public record ProductView(String id, String name, long priceMinor) {
}
