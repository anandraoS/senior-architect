package com.senior.coinledger.application.port;

import java.util.List;
import java.util.Optional;

/**
 * Port: the append-only event log, the single source of truth. Implemented by the memory and the PostgreSQL adapters,
 * which must agree on every rule below.
 *
 * <p>Rules: global positions start at 1, ascend and (in memory) have no gaps; versions per member are contiguous from 1;
 * the event id is {@code EV-} plus the six-digit position ({@link StoredEvent#eventIdFor(long)}); {@code recordedAt} comes
 * from the injected clock ({@link StoredEvent#recordedAtNow(java.time.Clock)}); {@link #reset()} restarts everything,
 * including the position counter. Every method may throw {@link StoreException} for an infrastructure failure.
 */
public interface EventStore {

    /**
     * Appends one event atomically.
     *
     * @param memberId        the member id
     * @param expectedVersion the version the caller believes the stream is at (0 for no events)
     * @param event           the event to store
     * @return {@link AppendOutcome.Duplicate} when the member already has an event with this command id (checked FIRST);
     *         {@link AppendOutcome.Conflict} with the actual version when it differs from {@code expectedVersion};
     *         otherwise {@link AppendOutcome.Appended} with the event stored at {@code expectedVersion + 1}
     */
    AppendOutcome append(String memberId, int expectedVersion, NewEvent event);

    /**
     * Finds the event a command already produced.
     *
     * @param memberId  the member id
     * @param commandId the command id
     * @return the event, or empty
     */
    Optional<StoredEvent> findByCommand(String memberId, String commandId);

    /**
     * Loads a member's events after a version.
     *
     * @param memberId     the member id
     * @param afterVersion events with a version greater than this are returned
     * @return the events in ascending version order (empty for an unknown member)
     */
    List<StoredEvent> loadStream(String memberId, int afterVersion);

    /**
     * The current version of a member's stream.
     *
     * @param memberId the member id
     * @return the highest version, 0 when the member has no events
     */
    int currentVersion(String memberId);

    /**
     * Reads the global log after a position (what the projector polls).
     *
     * @param position events with a position greater than this are returned
     * @param limit    the most events to return
     * @return the events in ascending position order
     */
    List<StoredEvent> readAfter(long position, int limit);

    /**
     * The highest position in the log.
     *
     * @return the position, 0 for an empty log
     */
    long headPosition();

    /**
     * Finds one event by its id.
     *
     * @param eventId the event id
     * @return the event, or empty
     */
    Optional<StoredEvent> findByEventId(String eventId);

    /**
     * Lists every member that has at least one event.
     *
     * @return the member ids (order not specified; the caller sorts)
     */
    List<String> memberIds();

    /**
     * The most recent events (for the lab view).
     *
     * @param memberOrNull a member id, or null for every member
     * @param limit        the most events to return (the LAST {@code limit} events)
     * @return those events, oldest first
     */
    List<StoredEvent> recent(String memberOrNull, int limit);

    /** Removes every event and restarts the position counter at 1 (lab reset). */
    void reset();
}
