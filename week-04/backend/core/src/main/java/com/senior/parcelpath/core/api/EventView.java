package com.senior.parcelpath.core.api;

/**
 * Wire view of one tracking event.
 *
 * @param seq        1-based sequence number within the parcel history
 * @param status     {@code CREATED}, {@code IN_TRANSIT} or {@code DELIVERED}
 * @param location   city or hub where the event happened
 * @param note       free text, empty string when none
 * @param occurredAt UTC ISO-8601 instant with seconds and {@code Z}, for example {@code 2026-01-01T00:00:00Z}
 */
public record EventView(int seq, String status, String location, String note, String occurredAt) {
}
