package com.senior.coinledger.application.port;

/**
 * Read model row: one line of a member's history, built by the projector from one (upcast) event.
 *
 * @param version      the event version
 * @param eventId      the event id
 * @param type         the event type name
 * @param points       the points moved
 * @param reason       the reason (LEGACY for an upcast legacy event)
 * @param recordedAt   the recording instant text of the event
 * @param balanceAfter the projected balance after this event
 */
public record HistoryEntry(int version, String eventId, String type, long points, String reason, String recordedAt,
                           long balanceAfter) {
}
