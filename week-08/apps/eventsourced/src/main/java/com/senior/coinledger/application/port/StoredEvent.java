package com.senior.coinledger.application.port;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Port value: an event as the store holds it (the immutable fact plus its place in the log).
 *
 * <p>The two static helpers give every store implementation the same id and time format, so that the memory store and the
 * database store cannot drift apart.
 *
 * @param position      the global position in the log (from 1, ascending)
 * @param eventId       {@code EV-} plus the position as six digits
 * @param memberId      the member (aggregate) id
 * @param version       the per-member version (contiguous from 1)
 * @param schemaVersion the payload schema version the row was written with (never rewritten)
 * @param type          the event type name
 * @param payload       the raw stored JSON text
 * @param commandId     the idempotency key of the causing command
 * @param recordedAt    UTC ISO-8601 instant with seconds, from the application clock at append time
 */
public record StoredEvent(long position, String eventId, String memberId, int version, int schemaVersion, String type,
                          String payload, String commandId, String recordedAt) {

    /**
     * The event id of a global position.
     *
     * @param position the global position (at least 1)
     * @return for example {@code EV-000001}
     */
    public static String eventIdFor(long position) {
        return String.format(Locale.ROOT, "EV-%06d", position);
    }

    /**
     * The {@code recordedAt} text for the current instant of a clock.
     *
     * @param clock the application clock
     * @return an ISO-8601 UTC instant truncated to seconds, for example {@code 2026-01-01T00:00:05Z}
     */
    public static String recordedAtNow(Clock clock) {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }
}
