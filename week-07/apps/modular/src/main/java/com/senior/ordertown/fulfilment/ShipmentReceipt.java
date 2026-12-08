package com.senior.ordertown.fulfilment;

/**
 * Module API of {@code fulfilment}: what a {@link FulfilmentPort} answers when a shipment exists (created now, or created
 * earlier for the same order: shipping is idempotent per order).
 *
 * @param shipmentId   {@code SHP-} plus six digits
 * @param orderId      the shipped order
 * @param carrier      the carrier name ({@code SIMPOST})
 * @param trackingCode {@code TRK-} plus the six digits of the shipment id
 * @param status       the shipment status ({@code SHIPPED})
 */
public record ShipmentReceipt(String shipmentId, String orderId, String carrier, String trackingCode, String status) {
}
