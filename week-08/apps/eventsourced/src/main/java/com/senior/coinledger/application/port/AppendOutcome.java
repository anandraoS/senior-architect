package com.senior.coinledger.application.port;

/**
 * Port value: the three possible answers of {@link EventStore#append}. Sealed, so a {@code switch} must handle all of them.
 *
 * <ul>
 *   <li>{@link Appended}: the event was stored.</li>
 *   <li>{@link Duplicate}: the member already has an event with this command id (idempotency); nothing was stored.</li>
 *   <li>{@link Conflict}: another writer got there first (optimistic concurrency); nothing was stored.</li>
 * </ul>
 * A store checks Duplicate BEFORE Conflict, so a retried command whose first attempt succeeded is never reported as a conflict.
 */
public sealed interface AppendOutcome permits AppendOutcome.Appended, AppendOutcome.Duplicate, AppendOutcome.Conflict {

    /**
     * The event was stored.
     *
     * @param event the stored event
     */
    record Appended(StoredEvent event) implements AppendOutcome {
    }

    /**
     * An event with the same member and command id exists.
     *
     * @param existing the event that was stored earlier
     */
    record Duplicate(StoredEvent existing) implements AppendOutcome {
    }

    /**
     * The expected version did not match the stream.
     *
     * @param actualVersion the actual current version of the member's stream
     */
    record Conflict(int actualVersion) implements AppendOutcome {
    }
}
