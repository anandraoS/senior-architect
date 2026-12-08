package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model (area inventory): the stock of one product, a SHARED MUTABLE class.
 *
 * <p>BASELINE FLAW: the inventory repository returns the live object, and the order service, the shipment service and the
 * consistency check all read or change {@code onHand} and {@code reserved} on it. The accessors are synchronized only so
 * that a reader sees the last write; the invariants (reserved never above on hand) are enforced by whoever remembers to,
 * not by this class. The modular app keeps the quantities private to the inventory module and publishes immutable
 * {@code StockView} snapshots.
 */
public class InventoryRecord {

    private final String productId;
    private int onHand;
    private int reserved;

    /**
     * Creates a stock record.
     *
     * @param productId product id
     * @param onHand    physical units
     */
    public InventoryRecord(String productId, int onHand) {
        this.productId = productId;
        this.onHand = onHand;
        this.reserved = 0;
    }

    /** Product id. */
    public String getProductId() {
        return productId;
    }

    /** Physical units. */
    public synchronized int getOnHand() {
        return onHand;
    }

    /** Replaces the physical units (BASELINE FLAW: any caller may). */
    public synchronized void setOnHand(int onHand) {
        this.onHand = onHand;
    }

    /** Units promised to orders that are not yet shipped. */
    public synchronized int getReserved() {
        return reserved;
    }

    /** Replaces the reserved units (BASELINE FLAW: any caller may). */
    public synchronized void setReserved(int reserved) {
        this.reserved = reserved;
    }

    /** Units that can still be reserved: on hand minus reserved. */
    public synchronized int available() {
        return onHand - reserved;
    }

    /** The contract JSON shape: productId, onHand, reserved, available. */
    public synchronized Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("productId", productId);
        view.put("onHand", onHand);
        view.put("reserved", reserved);
        view.put("available", onHand - reserved);
        return view;
    }
}
