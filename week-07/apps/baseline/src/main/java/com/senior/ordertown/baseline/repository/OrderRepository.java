package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.model.OrderRecord;

/**
 * Repository (area order): the in-memory orders ordered by order id, and the {@code ORD-} id sequence.
 *
 * <p>BASELINE FLAW: every other area uses this repository: {@code BillingService} and {@code ShipmentService} look the
 * order up and change its status here (the call-back cycles), and {@code InventoryService} reads it to compute what is
 * reserved. The repository hands out the live {@link OrderRecord}. In the modular app only the ordering module can see its
 * store; the others learn about an order through events.
 */
@Component
public class OrderRepository {

    private final Map<String, OrderRecord> orders = new TreeMap<>();
    private int sequence;

    /** Restores the empty state and restarts the id sequence (lab reset). */
    public synchronized void reset() {
        orders.clear();
        sequence = 0;
    }

    /** The next order id, {@code ORD-000001} and so on. */
    public synchronized String nextId() {
        sequence++;
        return String.format("ORD-%06d", sequence);
    }

    /** Stores (or replaces) an order. */
    public synchronized void save(OrderRecord order) {
        orders.put(order.getOrderId(), order);
    }

    /** One order or null; the record is the live object. */
    public synchronized OrderRecord find(String orderId) {
        return orders.get(orderId);
    }

    /** All orders ordered by order id; the records are the live objects. */
    public synchronized List<OrderRecord> findAll() {
        return new ArrayList<>(orders.values());
    }
}
