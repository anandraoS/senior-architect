package com.senior.ordertown.fulfilment.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (fulfilment): the private in-memory state of the module: the recorded shipments, the lines remembered
 * from {@code OrderConfirmed} (an {@code InvoiceIssued} event does not carry them), the processed event ids (idempotent
 * consumer), the cancelled orders and the ignored-delivery counter. A lab reset clears all of it.
 *
 * <p>This store is the module's own copy of the shipments; the shipment sequence of the in-process adapter is a separate
 * piece of state (see the local adapter) because in remote mode the sequence belongs to the other process.
 */
@Component
public class InMemoryShipmentStore implements Resettable {

    private final Map<String, ShipmentView> shipmentsByOrder = new LinkedHashMap<>();
    private final Map<String, List<StockLine>> linesByOrder = new LinkedHashMap<>();
    private final Set<String> processedEvents = new HashSet<>();
    private final Set<String> cancelledOrders = new HashSet<>();
    private long ignored;

    /**
     * Records an event id as processed.
     *
     * @param eventId the envelope event id
     * @return true when the id was new, false when it had been processed before
     */
    public synchronized boolean markProcessed(String eventId) {
        return processedEvents.add(eventId);
    }

    /**
     * Tells whether an event id was processed.
     *
     * @param eventId the envelope event id
     * @return true when it was processed before
     */
    public synchronized boolean isProcessed(String eventId) {
        return processedEvents.contains(eventId);
    }

    /**
     * Remembers the lines of a confirmed order (an immutable copy).
     *
     * @param orderId the order id
     * @param lines   the lines from {@code OrderConfirmed}
     */
    public synchronized void rememberLines(String orderId, List<StockLine> lines) {
        linesByOrder.put(orderId, List.copyOf(lines));
    }

    /**
     * The remembered lines of an order.
     *
     * @param orderId the order id
     * @return the lines, or empty when no {@code OrderConfirmed} was seen
     */
    public synchronized Optional<List<StockLine>> linesOf(String orderId) {
        return Optional.ofNullable(linesByOrder.get(orderId));
    }

    /**
     * Remembers that an order was cancelled.
     *
     * @param orderId the cancelled order
     */
    public synchronized void markCancelled(String orderId) {
        cancelledOrders.add(orderId);
    }

    /**
     * Tells whether the order was cancelled.
     *
     * @param orderId the order id
     * @return true when a cancellation was seen
     */
    public synchronized boolean isCancelled(String orderId) {
        return cancelledOrders.contains(orderId);
    }

    /**
     * Stores a shipment view, keyed by its order.
     *
     * @param view the shipment
     */
    public synchronized void save(ShipmentView view) {
        shipmentsByOrder.put(view.orderId(), view);
    }

    /**
     * Tells whether a shipment is recorded for the order.
     *
     * @param orderId the order id
     * @return true when the order was shipped
     */
    public synchronized boolean isShipped(String orderId) {
        return shipmentsByOrder.containsKey(orderId);
    }

    /**
     * Finds the shipment of an order.
     *
     * @param orderId the order id
     * @return the shipment or empty
     */
    public synchronized Optional<ShipmentView> findByOrder(String orderId) {
        return Optional.ofNullable(shipmentsByOrder.get(orderId));
    }

    /**
     * All shipments ordered by shipment id.
     *
     * @return an immutable snapshot
     */
    public synchronized List<ShipmentView> list() {
        List<ShipmentView> all = new ArrayList<>(shipmentsByOrder.values());
        all.sort(Comparator.comparing(ShipmentView::shipmentId));
        return List.copyOf(all);
    }

    /** Counts one ignored delivery (duplicate, cancelled order or order already shipped). */
    public synchronized void countIgnored() {
        ignored++;
    }

    /**
     * The ignored-delivery counter.
     *
     * @return the number of ignored deliveries since the last reset
     */
    public synchronized long ignoredCount() {
        return ignored;
    }

    @Override
    public synchronized void reset() {
        shipmentsByOrder.clear();
        linesByOrder.clear();
        processedEvents.clear();
        cancelledOrders.clear();
        ignored = 0;
    }
}
