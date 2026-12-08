package com.senior.ordertown.ordering.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (ordering): the module-private, thread-safe order store.
 *
 * <p>Role: owner of all order state. ONE lock guards the map, every {@link Order} inside it and the ignored-events
 * counter. Mutable {@link Order} objects never leave the store: callers get immutable {@link OrderView} snapshots, and
 * a state change goes through {@link #moveTo(String, OrderStatus)}, which decides and applies atomically, so two
 * concurrent cancels (or a cancel racing a late event) have exactly one winner.
 */
@Component
public class InMemoryOrderStore implements Resettable {

    /** The result of a requested transition. */
    public enum Outcome {
        /** The state machine allowed the move and it was applied. */
        APPLIED,
        /** The order exists but the move is not allowed from its current state; nothing changed. */
        REJECTED,
        /** There is no such order; nothing changed. */
        UNKNOWN_ORDER
    }

    /**
     * Outcome of {@link #moveTo(String, OrderStatus)}.
     *
     * @param outcome what happened
     * @param view    the snapshot AFTER the attempt (the current state also for REJECTED), or {@code null} for
     *                {@link Outcome#UNKNOWN_ORDER}
     * @param stockLines the order's lines as stock lines (empty for UNKNOWN_ORDER), what an event about it carries
     */
    public record Move(Outcome outcome, OrderView view, List<StockLine> stockLines) {
    }

    private final Object lock = new Object();
    private final Map<String, Order> orders = new TreeMap<>();
    private long duplicatesIgnored;

    /**
     * Stores a new order.
     *
     * @param order the order (its id must be new)
     * @throws IllegalStateException when an order with that id exists
     */
    public void add(Order order) {
        Objects.requireNonNull(order, "order");
        synchronized (lock) {
            if (orders.putIfAbsent(order.orderId(), order) != null) {
                throw new IllegalStateException("duplicate order id " + order.orderId());
            }
        }
    }

    /**
     * Reads one order.
     *
     * @param orderId the id (any text)
     * @return a snapshot, or empty
     */
    public Optional<OrderView> find(String orderId) {
        synchronized (lock) {
            Order order = orderId == null ? null : orders.get(orderId);
            return order == null ? Optional.empty() : Optional.of(order.toView());
        }
    }

    /**
     * Reads all orders.
     *
     * @return snapshots ordered by order id
     */
    public List<OrderView> list() {
        synchronized (lock) {
            List<OrderView> result = new ArrayList<>();
            for (Order order : orders.values()) {
                result.add(order.toView());
            }
            return List.copyOf(result);
        }
    }

    /**
     * Asks the order's state machine to move to {@code target}, atomically.
     *
     * @param orderId the order id
     * @param target  the wanted state
     * @return what happened, with the snapshot after the attempt
     */
    public Move moveTo(String orderId, OrderStatus target) {
        synchronized (lock) {
            Order order = orderId == null ? null : orders.get(orderId);
            if (order == null) {
                return new Move(Outcome.UNKNOWN_ORDER, null, List.of());
            }
            boolean moved = order.moveTo(target);
            return new Move(moved ? Outcome.APPLIED : Outcome.REJECTED, order.toView(), order.stockLines());
        }
    }

    /** Counts one event the ordering module ignored (duplicate id or invalid transition). */
    public void recordDuplicateIgnored() {
        synchronized (lock) {
            duplicatesIgnored++;
        }
    }

    /**
     * The ignored-events counter.
     *
     * @return the number of ignored events since the last reset
     */
    public long duplicateEventsIgnored() {
        synchronized (lock) {
            return duplicatesIgnored;
        }
    }

    /** Deletes every order and zeroes the counter (lab reset). */
    @Override
    public void reset() {
        synchronized (lock) {
            orders.clear();
            duplicatesIgnored = 0;
        }
    }
}
