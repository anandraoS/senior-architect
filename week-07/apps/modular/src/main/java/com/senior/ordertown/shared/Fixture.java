package com.senior.ordertown.shared;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared kernel: the constants of the fixture every module agrees on. Product names and prices belong to the catalog
 * module; only the currency and the initial stock (needed by inventory to reset itself and by the consistency report to
 * check the invariants) are published here.
 */
public final class Fixture {

    /** The only currency. Money is always a {@code long} number of minor units. */
    public static final String CURRENCY = "INR";

    /** Initial stock per product id: P1 5, P2 1, in this (insertion) order; unmodifiable. */
    public static final Map<String, Integer> INITIAL_STOCK = initialStock();

    private Fixture() {
    }

    private static Map<String, Integer> initialStock() {
        Map<String, Integer> stock = new LinkedHashMap<>();
        stock.put("P1", 5);
        stock.put("P2", 1);
        return Collections.unmodifiableMap(stock);
    }
}
