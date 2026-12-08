package com.senior.ordertown.baseline.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.model.ShipmentRecord;

/**
 * Repository (area shipment): the in-memory shipments ordered by shipment id, and the {@code SHP-} id sequence.
 *
 * <p>BASELINE FLAW: {@code OrderService.place} calls this repository directly to ask "was this order already shipped?",
 * and {@code ShipmentService} writes to it. Because the order service reaches the shipment STORE, the shipment area cannot
 * be moved behind an interface or into another process. The modular app puts {@code FulfilmentPort} between the two, so
 * the fulfilment module could be extracted into {@code fulfilment-service} without touching the order code.
 */
@Component
public class ShipmentRepository {

    private final Map<String, ShipmentRecord> shipments = new TreeMap<>();
    private int sequence;

    /** Restores the empty state and restarts the id sequence (lab reset). */
    public synchronized void reset() {
        shipments.clear();
        sequence = 0;
    }

    /** The next shipment id, {@code SHP-000001} and so on. */
    public synchronized String nextId() {
        sequence++;
        return String.format("SHP-%06d", sequence);
    }

    /** Stores a shipment. */
    public synchronized void save(ShipmentRecord shipment) {
        shipments.put(shipment.getShipmentId(), shipment);
    }

    /** The first shipment of an order or null. */
    public synchronized ShipmentRecord findByOrder(String orderId) {
        for (ShipmentRecord shipment : shipments.values()) {
            if (shipment.getOrderId().equals(orderId)) {
                return shipment;
            }
        }
        return null;
    }

    /** All shipments ordered by shipment id; the records are the live objects. */
    public synchronized List<ShipmentRecord> findAll() {
        return new ArrayList<>(shipments.values());
    }
}
