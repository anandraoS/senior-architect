package com.senior.parcelpath.core.domain;

import java.time.Instant;

/**
 * One immutable event of a parcel history.
 *
 * @param seq        1-based sequence number, contiguous within the parcel
 * @param status     status reported by the event
 * @param location   city or hub
 * @param note       free text, never null (empty string when none)
 * @param occurredAt instant of the event, whole seconds
 * @param eventId    client idempotency key; {@code null} for fixture events
 */
public record TrackingEvent(int seq, ParcelStatus status, String location, String note, Instant occurredAt,
                            String eventId) {
}
