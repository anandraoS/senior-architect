package com.senior.parcelpath.core.domain;

import java.time.Instant;

/**
 * Immutable snapshot of a parcel. A status change creates a new instance.
 *
 * @param id                the tracking number {@code PP-nnnnnn}
 * @param status            current status
 * @param origin            origin city
 * @param destination       destination city
 * @param weightGrams       weight in grams
 * @param courierId         assigned courier {@code CR-nn}
 * @param createdAt         creation instant
 * @param estimatedDelivery estimated delivery instant, {@code null} when the parcel is DELIVERED
 */
public record Parcel(String id, ParcelStatus status, String origin, String destination, int weightGrams,
                     String courierId, Instant createdAt, Instant estimatedDelivery) {
}
