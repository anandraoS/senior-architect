package com.senior.coinledger.application.port;

/**
 * Port value: an event about to be appended (no position, no id, no version, no time yet: the event store assigns them).
 *
 * @param type          the event type name ({@code PointsEarned} or {@code PointsRedeemed})
 * @param schemaVersion the payload schema version (1 legacy, 2 current)
 * @param payload       the payload as JSON text
 * @param commandId     the idempotency key of the command that caused the event
 */
public record NewEvent(String type, int schemaVersion, String payload, String commandId) {
}
