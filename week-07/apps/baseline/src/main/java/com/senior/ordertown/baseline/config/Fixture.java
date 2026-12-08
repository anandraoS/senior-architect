package com.senior.ordertown.baseline.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared constants (area {@code other}): the OrderTown fixture, products P1 and P2 and their initial stock, plus the
 * currency. Money is {@code long} minor units.
 *
 * <p>BASELINE FLAW: the catalog repository, the inventory repository and the consistency check all read this one class, so
 * a change of the fixture touches three areas at once. In the modular app the catalog owns the products, the inventory
 * owns its initial stock, and the shared kernel keeps only the constants both modules must agree on.
 */
public final class Fixture {

    /** The only currency. */
    public static final String CURRENCY = "INR";

    /**
     * One fixture product.
     *
     * @param id         product id
     * @param name       display name
     * @param priceMinor unit price in minor units
     */
    public record Item(String id, String name, long priceMinor) {
    }

    /** The fixture products, ordered by id. */
    public static final List<Item> PRODUCTS = List.of(
            new Item("P1", "Notebook", 25000L),
            new Item("P2", "Desk Lamp", 120000L));

    /** Initial stock per product id, in id order: P1 5, P2 1. */
    public static final Map<String, Integer> INITIAL_STOCK;

    static {
        Map<String, Integer> stock = new LinkedHashMap<>();
        stock.put("P1", 5);
        stock.put("P2", 1);
        INITIAL_STOCK = Collections.unmodifiableMap(stock);
    }

    private Fixture() {
    }
}
