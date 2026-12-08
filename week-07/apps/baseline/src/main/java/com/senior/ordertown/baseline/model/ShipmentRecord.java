package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model (area shipment): a simulated shipment, a SHARED MUTABLE class.
 *
 * <p>BASELINE FLAW: the order service checks the shipment repository directly before shipping, the shipment service stores
 * the record and then also changes stock and order state, and the consistency check counts shipments per order. The modular
 * app keeps shipments inside the fulfilment module behind the {@code FulfilmentPort} interface, which is what makes the
 * module extractable into its own service; this class cannot be extracted because three other areas hold it.
 */
public class ShipmentRecord {

    private final String shipmentId;
    private final String orderId;
    private final String carrier;
    private final String trackingCode;
    private String status;
    private final String shippedAt;

    /**
     * Creates a shipment.
     *
     * @param shipmentId   {@code SHP-} plus six digits
     * @param orderId      the shipped order
     * @param carrier      carrier name
     * @param trackingCode {@code TRK-} plus the six digits of the shipment id
     * @param status       shipment status
     * @param shippedAt    contract timestamp
     */
    public ShipmentRecord(String shipmentId, String orderId, String carrier, String trackingCode, String status,
                          String shippedAt) {
        this.shipmentId = shipmentId;
        this.orderId = orderId;
        this.carrier = carrier;
        this.trackingCode = trackingCode;
        this.status = status;
        this.shippedAt = shippedAt;
    }

    /** Shipment id. */
    public String getShipmentId() {
        return shipmentId;
    }

    /** Shipped order id. */
    public String getOrderId() {
        return orderId;
    }

    /** Carrier name. */
    public String getCarrier() {
        return carrier;
    }

    /** Tracking code. */
    public String getTrackingCode() {
        return trackingCode;
    }

    /** Shipment status. */
    public String getStatus() {
        return status;
    }

    /** Replaces the status (BASELINE FLAW). */
    public void setStatus(String status) {
        this.status = status;
    }

    /** Ship timestamp. */
    public String getShippedAt() {
        return shippedAt;
    }

    /** The contract JSON shape: shipmentId, orderId, carrier, trackingCode, status, shippedAt. */
    public Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("shipmentId", shipmentId);
        view.put("orderId", orderId);
        view.put("carrier", carrier);
        view.put("trackingCode", trackingCode);
        view.put("status", status);
        view.put("shippedAt", shippedAt);
        return view;
    }
}
