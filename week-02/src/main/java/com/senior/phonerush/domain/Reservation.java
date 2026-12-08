package com.senior.phonerush.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * A stock reservation row.
 *
 * @param id             server-generated identifier
 * @param idempotencyKey the client's key; unique across all reservations
 * @param shopperId      the buyer
 * @param sku            the reserved product
 * @param qty            reserved units (positive)
 * @param status         current lifecycle state
 * @param paymentRef     simulated payment reference once confirmed, otherwise null
 * @param createdAt      creation time (injected clock)
 * @param expiresAt      deadline after which an unconfirmed reservation is released
 * @param updatedAt      last state change
 */
public record Reservation(
        UUID id,
        String idempotencyKey,
        String shopperId,
        String sku,
        int qty,
        ReservationStatus status,
        String paymentRef,
        Instant createdAt,
        Instant expiresAt,
        Instant updatedAt) {
}
