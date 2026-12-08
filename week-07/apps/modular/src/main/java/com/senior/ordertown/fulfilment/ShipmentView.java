package com.senior.ordertown.fulfilment;

/**
 * Module API of {@code fulfilment}: the read-only view of one shipment as the monolith recorded it. Fields the remote
 * service may add later (for example an estimated delivery) are deliberately NOT here: the tolerant reader drops them.
 *
 * <p>Component order is the JSON field order of the contract: shipmentId, orderId, carrier, trackingCode, status,
 * shippedAt.
 *
 * @param shipmentId   {@code SHP-} plus six digits
 * @param orderId      the shipped order
 * @param carrier      {@code SIMPOST}
 * @param trackingCode {@code TRK-} plus the six digits of the shipment id
 * @param status       {@code SHIPPED}
 * @param shippedAt    UTC ISO-8601 with seconds, taken from the injected clock when the receipt was recorded
 */
public record ShipmentView(
        String shipmentId,
        String orderId,
        String carrier,
        String trackingCode,
        String status,
        String shippedAt) {
}
