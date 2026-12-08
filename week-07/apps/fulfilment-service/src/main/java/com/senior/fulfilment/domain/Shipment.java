package com.senior.fulfilment.domain;

import java.util.List;
import java.util.Objects;

/**
 * Domain entity: one created shipment. Framework-free and immutable. The lines are kept only so that a repeated request for
 * the same order can be recognised as a replay or as a conflict (see {@link ShipmentRules#decide}); they are not part of the
 * HTTP answer.
 *
 * @param shipmentId   {@code SHP-} plus six digits
 * @param orderId      the order this shipment belongs to ({@code ORD-} plus six digits)
 * @param carrier      always {@link ShipmentRules#CARRIER}
 * @param trackingCode {@code TRK-} plus the six digits of the shipment id
 * @param status       always {@link ShipmentRules#STATUS}
 * @param lines        the shipped lines as requested (defensively copied)
 */
public record Shipment(String shipmentId, String orderId, String carrier, String trackingCode, String status,
                       List<Line> lines) {

    /** Validates presence and copies the line list so the record is deeply immutable. */
    public Shipment {
        Objects.requireNonNull(shipmentId, "shipmentId");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(carrier, "carrier");
        Objects.requireNonNull(trackingCode, "trackingCode");
        Objects.requireNonNull(status, "status");
        lines = List.copyOf(lines);
    }

    /**
     * One requested line.
     *
     * @param productId the product id as sent
     * @param quantity  the quantity as sent (the rules decide whether it is in range)
     */
    public record Line(String productId, int quantity) {

        /** Requires a product id. */
        public Line {
            Objects.requireNonNull(productId, "productId");
        }
    }
}
