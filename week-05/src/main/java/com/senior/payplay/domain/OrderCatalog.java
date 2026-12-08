package com.senior.payplay.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The fixed fixture of orders: O1 INR 999.00, O2 INR 2500.00, O3 INR 49.50 (amounts in minor units).
 * Immutable after construction, therefore safe to share between threads without locking.
 *
 * <p>Principle: Information Expert. The catalog is the only class that knows which orders exist.
 */
public final class OrderCatalog {

    private final List<Order> orders = List.of(
            new Order("O1", 99_900L, "INR"),
            new Order("O2", 250_000L, "INR"),
            new Order("O3", 4_950L, "INR"));

    private final Map<String, Order> byId = Map.of(
            "O1", orders.get(0),
            "O2", orders.get(1),
            "O3", orders.get(2));

    public OrderCatalog() {
        // fixture only: nothing to configure
    }

    /** The order with this exact id, empty for null or unknown ids. */
    public Optional<Order> find(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byId.get(id));
    }

    /** All orders in ascending id order; the list is unmodifiable. */
    public List<Order> all() {
        return orders;
    }
}
