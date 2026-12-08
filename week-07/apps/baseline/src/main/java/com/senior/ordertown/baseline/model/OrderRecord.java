package com.senior.ordertown.baseline.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.senior.ordertown.baseline.config.Fixture;

/**
 * Model (area order): the order, a SHARED MUTABLE class that the order, inventory, billing and shipment areas all hold and
 * change.
 *
 * <p>BASELINE FLAW: {@code BillingService} and {@code ShipmentService} move the order forward by calling
 * {@link #setStatus} on the very object that {@code OrderService} stored, and {@code InventoryService} reads it to compute
 * reservations. There is no aggregate that owns the state machine, so nothing stops a caller from jumping from CONFIRMED to
 * SHIPPED. The modular app keeps {@code Order} private to the ordering module and changes it only through its own
 * subscriber, which ignores (and counts) an event whose transition is invalid.
 */
public class OrderRecord {

    private final String orderId;
    private final String customerId;
    private volatile OrderStatus status;
    private final List<OrderLineRecord> lines;
    private final long totalMinor;
    private final String createdAt;

    /**
     * Creates an order.
     *
     * @param orderId    {@code ORD-} plus six digits
     * @param customerId customer id
     * @param status     initial status
     * @param lines      priced lines (the list is kept, not copied: BASELINE FLAW)
     * @param totalMinor sum of the line totals, no tax
     * @param createdAt  contract timestamp
     */
    public OrderRecord(String orderId, String customerId, OrderStatus status, List<OrderLineRecord> lines,
                       long totalMinor, String createdAt) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.status = status;
        this.lines = lines;
        this.totalMinor = totalMinor;
        this.createdAt = createdAt;
    }

    /** Order id. */
    public String getOrderId() {
        return orderId;
    }

    /** Customer id. */
    public String getCustomerId() {
        return customerId;
    }

    /** Current lifecycle status. */
    public OrderStatus getStatus() {
        return status;
    }

    /** Sets the status with no transition check (BASELINE FLAW). */
    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    /** The live line list (BASELINE FLAW: not a copy). */
    public List<OrderLineRecord> getLines() {
        return lines;
    }

    /** Sum of the line totals. */
    public long getTotalMinor() {
        return totalMinor;
    }

    /** Creation timestamp. */
    public String getCreatedAt() {
        return createdAt;
    }

    /** The contract JSON shape: orderId, customerId, status, lines, totalMinor, currency, createdAt. */
    public Map<String, Object> toView() {
        List<Object> lineViews = new ArrayList<>();
        for (OrderLineRecord line : lines) {
            lineViews.add(line.toView());
        }
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("orderId", orderId);
        view.put("customerId", customerId);
        view.put("status", status.name());
        view.put("lines", lineViews);
        view.put("totalMinor", totalMinor);
        view.put("currency", Fixture.CURRENCY);
        view.put("createdAt", createdAt);
        return view;
    }
}
