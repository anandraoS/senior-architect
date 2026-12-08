package com.senior.parcelpath.core.api;

/**
 * Result of posting a courier event: 201 when {@code replayed} is false, 200 when the same event id with the same
 * content was already stored (nothing is appended).
 *
 * @param eventId  the client supplied idempotency key
 * @param event    the stored event
 * @param replayed true when the event had already been applied
 */
public record AddEventResult(String eventId, EventView event, boolean replayed) {
}
