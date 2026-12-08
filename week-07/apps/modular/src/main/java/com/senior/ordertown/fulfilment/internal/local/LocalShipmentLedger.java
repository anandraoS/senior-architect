package com.senior.ordertown.fulfilment.internal.local;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (fulfilment, in-process adapter): the state of the local shipping mechanism: the shipment sequence and
 * the receipt already created per order. It is a separate class that implements {@link Resettable} so that the platform's
 * lab reset (which resets every {@code Resettable} bean) restarts the sequence at {@code SHP-000001}, exactly like the
 * extracted service does on its own reset. It exists as a bean only in in-process mode (see {@code PortSelection}).
 */
public final class LocalShipmentLedger implements Resettable {

    /** Carrier of every simulated shipment. */
    static final String CARRIER = "SIMPOST";

    /** Status of a created shipment. */
    static final String STATUS = "SHIPPED";

    private final Map<String, ShipmentReceipt> receiptsByOrder = new LinkedHashMap<>();
    private int sequence;

    /**
     * Returns the receipt of the order, creating the shipment the first time (idempotent per order id).
     *
     * @param orderId the order to ship
     * @return the existing or the new receipt
     */
    public synchronized ShipmentReceipt shipmentFor(String orderId) {
        ShipmentReceipt existing = receiptsByOrder.get(orderId);
        if (existing != null) {
            return existing;
        }
        sequence++;
        String digits = String.format(Locale.ROOT, "%06d", sequence);
        ShipmentReceipt created = new ShipmentReceipt("SHP-" + digits, orderId, CARRIER, "TRK-" + digits, STATUS);
        receiptsByOrder.put(orderId, created);
        return created;
    }

    /**
     * The number of shipments created since the last reset.
     *
     * @return the count
     */
    public synchronized int size() {
        return receiptsByOrder.size();
    }

    @Override
    public synchronized void reset() {
        receiptsByOrder.clear();
        sequence = 0;
    }
}
