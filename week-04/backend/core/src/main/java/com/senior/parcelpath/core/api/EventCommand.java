package com.senior.parcelpath.core.api;

/**
 * Request body of {@code POST /api/v1/parcels/{id}/events}. Fields are validated by
 * {@code TrackingService.addEvent}; a {@code null} component means the property was missing.
 *
 * @param eventId  idempotency key, regex {@code ^[A-Za-z0-9._-]{8,64}$}
 * @param status   target status name ({@code IN_TRANSIT} or {@code DELIVERED})
 * @param location regex {@code ^[A-Za-z0-9 .,'-]{1,60}$}
 * @param note     optional, at most 200 characters without control characters; {@code null} is stored as empty
 */
public record EventCommand(String eventId, String status, String location, String note) {
}
