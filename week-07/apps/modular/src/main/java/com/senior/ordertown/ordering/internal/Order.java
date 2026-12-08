package com.senior.ordertown.ordering.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (ordering): the order aggregate, owner of the state machine and of the invariants.
 *
 * <p>Role: domain object. Invariants enforced at creation: customer id, id and timestamp present, at least one line,
 * every quantity at least 1, every line total equal to {@code quantity * unitPrice}, and the order total computed here
 * as the sum of the line totals (so nobody can hand in an inconsistent total). The status only changes through
 * {@link #moveTo(OrderStatus)}, which consults {@link OrderStatus#canMoveTo(OrderStatus)}.
 *
 * <p>NOT thread-safe on its own: it is only ever touched inside {@link InMemoryOrderStore}, whose lock guards it;
 * outside the store only immutable {@link OrderView} snapshots travel.
 */
public final class Order {

    private final String orderId;
    private final String customerId;
    private final List<OrderLineView> lines;
    private final long totalMinor;
    private final String createdAt;
    private OrderStatus status = OrderStatus.CONFIRMED;

    private Order(String orderId, String customerId, List<OrderLineView> lines, long totalMinor, String createdAt) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.lines = lines;
        this.totalMinor = totalMinor;
        this.createdAt = createdAt;
    }

    /**
     * Prices one line with exact arithmetic.
     *
     * @param productId      the product
     * @param quantity       the quantity
     * @param unitPriceMinor the unit price in minor units
     * @return the line with {@code lineTotalMinor = quantity * unitPriceMinor}
     * @throws ArithmeticException when the product overflows a long
     */
    public static OrderLineView line(String productId, int quantity, long unitPriceMinor) {
        return new OrderLineView(productId, quantity, unitPriceMinor, Math.multiplyExact((long) quantity, unitPriceMinor));
    }

    /**
     * Creates a new order in state {@code CONFIRMED}.
     *
     * @param orderId    the order id
     * @param customerId the customer id
     * @param lines      the priced lines (at least one)
     * @param createdAt  the creation timestamp text
     * @return the aggregate
     * @throws IllegalArgumentException when an invariant is violated
     */
    public static Order confirmed(String orderId, String customerId, List<OrderLineView> lines, String createdAt) {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(createdAt, "createdAt");
        List<OrderLineView> copy = List.copyOf(Objects.requireNonNull(lines, "lines"));
        if (copy.isEmpty()) {
            throw new IllegalArgumentException("an order needs at least one line");
        }
        long total = 0;
        for (OrderLineView line : copy) {
            if (line.quantity() < 1) {
                throw new IllegalArgumentException("quantity must be at least 1 for " + line.productId());
            }
            if (line.lineTotalMinor() != Math.multiplyExact((long) line.quantity(), line.unitPriceMinor())) {
                throw new IllegalArgumentException("line total does not match quantity * unit price for " + line.productId());
            }
            total = Math.addExact(total, line.lineTotalMinor());
        }
        return new Order(orderId, customerId, copy, total, createdAt);
    }

    /**
     * Moves the order to {@code target} if the state machine allows it; otherwise leaves it untouched.
     *
     * @param target the wanted state
     * @return {@code true} when the status changed, {@code false} when the transition is invalid
     */
    public boolean moveTo(OrderStatus target) {
        if (!status.canMoveTo(target)) {
            return false;
        }
        status = target;
        return true;
    }

    /** @return the order id */
    public String orderId() {
        return orderId;
    }

    /** @return the current state */
    public OrderStatus status() {
        return status;
    }

    /** @return the sum of the line totals (no tax) */
    public long totalMinor() {
        return totalMinor;
    }

    /** @return the lines as shared-kernel stock lines (what an event or a reservation carries) */
    public List<StockLine> stockLines() {
        List<StockLine> result = new ArrayList<>();
        for (OrderLineView line : lines) {
            result.add(new StockLine(line.productId(), line.quantity()));
        }
        return List.copyOf(result);
    }

    /** @return an immutable snapshot of the current state */
    public OrderView toView() {
        return new OrderView(orderId, customerId, status.name(), lines, totalMinor, createdAt);
    }
}
