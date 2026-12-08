package com.senior.parcelpath.core.service;

import com.senior.parcelpath.core.api.AddEventResult;
import com.senior.parcelpath.core.api.EventCommand;
import com.senior.parcelpath.core.api.EventView;
import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.core.api.ParcelPage;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.ParcelSummary;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.core.domain.Cursor;
import com.senior.parcelpath.core.domain.Parcel;
import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.domain.TrackingEvent;

import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;

/**
 * The in-memory tracking service shared by the REST runtimes and the gRPC server. All business rules live here.
 *
 * <p>Concurrency: every parcel owns one {@link ReentrantLock}. An append ({@link #addEvent}) and every read of that
 * parcel take the same lock, so a reader always sees a status, an event count and a last event that belong together,
 * and two appends can never produce the same {@code seq}. Different parcels never contend. {@link #reset()} builds a
 * new array of parcel states and publishes it through a volatile field; calls already running keep working on the old
 * states.</p>
 *
 * <p>Pagination is keyset based (the cursor names the last item already delivered), so an event appended while a
 * client walks the history is never duplicated or skipped.</p>
 */
public final class TrackingService {

    private static final Pattern EVENT_ID = Pattern.compile("[A-Za-z0-9._-]{8,64}");
    private static final Pattern LOCATION = Pattern.compile("[A-Za-z0-9 .,'-]{1,60}");
    private static final int MAX_NOTE_LENGTH = 200;

    private final Clock clock;
    /** Index i holds parcel i + 1 (PP-000001 is at 0). Replaced as a whole by {@link #reset()}. */
    private volatile ParcelState[] states;

    /**
     * Creates the service and seeds the fixture of brief section 4.
     *
     * @param clock the clock used for the {@code occurredAt} of new events (truncated to seconds)
     */
    public TrackingService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
        reset();
    }

    /** Re-creates the fixture (100 parcels, 383 events) and forgets every courier event. */
    public void reset() {
        List<Fixture.Entry> entries = Fixture.build();
        ParcelState[] fresh = new ParcelState[entries.size()];
        for (int i = 0; i < fresh.length; i++) {
            fresh[i] = new ParcelState(entries.get(i));
        }
        this.states = fresh;
    }

    /**
     * Returns the tracking resource of a parcel.
     *
     * @param parcelId the tracking number
     * @return a consistent snapshot
     * @throws ParcelPathException 400 {@code invalid_parcel_id}, 404 {@code parcel_not_found}
     */
    public TrackingView tracking(String parcelId) {
        Snapshot snapshot = find(parcelId).snapshot();
        Parcel p = snapshot.parcel();
        return new TrackingView(
                p.id(),
                p.status().name(),
                p.origin(),
                p.destination(),
                p.weightGrams(),
                snapshot.eventCount(),
                toView(snapshot.last()),
                p.courierId(),
                p.estimatedDelivery() == null ? null : formatInstant(p.estimatedDelivery()));
    }

    /**
     * Returns one page of the history, oldest event first.
     *
     * @param parcelId     the tracking number
     * @param limit        page size 1..100
     * @param cursorOrNull cursor of the previous page; {@code null} or empty for the first page
     * @return the page; {@code nextCursor} is non-null only when more events remain
     * @throws ParcelPathException 400 {@code invalid_parcel_id}, {@code invalid_limit}, {@code invalid_cursor};
     *                             404 {@code parcel_not_found}
     */
    public HistoryPage history(String parcelId, int limit, String cursorOrNull) {
        requireValidId(parcelId);
        requireLimit(limit);
        int from = hasCursor(cursorOrNull) ? Cursor.decodeSeq(cursorOrNull) : 0;
        ParcelState state = find(parcelId);
        Slice slice = state.slice(from, limit);
        List<EventView> items = new ArrayList<>(slice.items().size());
        for (TrackingEvent event : slice.items()) {
            items.add(toView(event));
        }
        String next = null;
        if (slice.more()) {
            next = Cursor.encodeSeq(slice.items().get(slice.items().size() - 1).seq());
        }
        return new HistoryPage(parcelId, items, next, limit);
    }

    /**
     * Returns one page of the parcel list in ascending id order.
     *
     * @param status       optional status filter, {@code null} is the same as empty
     * @param limit        page size 1..100
     * @param cursorOrNull cursor of the previous page; {@code null} or empty for the first page
     * @return the page; {@code nextCursor} is non-null only when more matching parcels remain
     * @throws ParcelPathException 400 {@code invalid_limit}, {@code invalid_cursor}
     */
    public ParcelPage list(Optional<ParcelStatus> status, int limit, String cursorOrNull) {
        requireLimit(limit);
        Optional<ParcelStatus> filter = status == null ? Optional.empty() : status;
        // Array position of parcel n is n - 1, so "strictly after the cursor id n" starts at position n.
        int start = hasCursor(cursorOrNull) ? ParcelId.index(Cursor.decodeId(cursorOrNull)) : 0;
        ParcelState[] snapshot = this.states;
        List<ParcelSummary> items = new ArrayList<>();
        boolean more = false;
        for (int pos = start; pos < snapshot.length; pos++) {
            Parcel p = snapshot[pos].snapshot().parcel();
            if (filter.isPresent() && p.status() != filter.get()) {
                continue;
            }
            if (items.size() == limit) {
                more = true;
                break;
            }
            items.add(new ParcelSummary(p.id(), p.status().name(), p.origin(), p.destination()));
        }
        String next = more ? Cursor.encodeId(items.get(items.size() - 1).parcelId()) : null;
        return new ParcelPage(items, next, limit);
    }

    /**
     * Appends a courier event, idempotently by event id.
     *
     * <p>Order of checks: parcel id, parcel exists, eventId rule, status parse, location rule, note rule,
     * idempotency (same eventId and same content is a replay, different content is {@code event_id_reused}),
     * transition rule, append.</p>
     *
     * @param parcelId the tracking number
     * @param command  the event body, any component may be {@code null} (missing)
     * @return the stored event; {@code replayed} is true when nothing was appended
     * @throws ParcelPathException 400 {@code invalid_parcel_id}, {@code invalid_request}, {@code invalid_status};
     *                             404 {@code parcel_not_found}; 409 {@code event_id_reused}, {@code invalid_transition}
     */
    public AddEventResult addEvent(String parcelId, EventCommand command) {
        ParcelState state = find(parcelId);
        if (command == null) {
            throw invalidRequest("The request body is missing.");
        }
        String eventId = command.eventId();
        if (eventId == null || !EVENT_ID.matcher(eventId).matches()) {
            throw invalidRequest("eventId must be 8 to 64 characters of letters, digits, '.', '_' or '-'.");
        }
        if (command.status() == null) {
            throw invalidRequest("status is required.");
        }
        Optional<ParcelStatus> parsed = ParcelStatus.parse(command.status());
        if (parsed.isEmpty()) {
            throw new ParcelPathException(400, "invalid_status",
                    "status must be one of CREATED, IN_TRANSIT, DELIVERED.");
        }
        String location = command.location();
        if (location == null || !LOCATION.matcher(location).matches()) {
            throw invalidRequest("location must be 1 to 60 characters of letters, digits, space and . , ' -");
        }
        String note = command.note() == null ? "" : command.note();
        if (note.length() > MAX_NOTE_LENGTH || containsControlCharacter(note)) {
            throw invalidRequest("note must be at most 200 characters without control characters.");
        }
        Appended appended = state.append(eventId, parsed.get(), location, note, clock);
        return new AddEventResult(eventId, toView(appended.event()), appended.replayed());
    }

    /**
     * Returns the courier id to ask for an ETA.
     *
     * @param parcelId the tracking number
     * @return the courier id, for example {@code CR-03}
     * @throws ParcelPathException 400 {@code invalid_parcel_id}, 404 {@code parcel_not_found},
     *                             409 {@code already_delivered}
     */
    public String courierFor(String parcelId) {
        Parcel parcel = find(parcelId).snapshot().parcel();
        if (parcel.status() == ParcelStatus.DELIVERED) {
            throw new ParcelPathException(409, "already_delivered", "The parcel has already been delivered.");
        }
        return parcel.courierId();
    }

    /** Returns the number of parcels (100 for the fixture). */
    public int parcelCount() {
        return states.length;
    }

    /** Returns the total number of events over all parcels (383 for the fixture). */
    public int eventCount() {
        int total = 0;
        for (ParcelState state : this.states) {
            total += state.snapshot().eventCount();
        }
        return total;
    }

    // ---------------------------------------------------------------------------------------------- helpers

    private static void requireValidId(String parcelId) {
        if (!ParcelId.isValid(parcelId)) {
            throw new ParcelPathException(400, "invalid_parcel_id", "The parcel id must look like PP-000001.");
        }
    }

    private static void requireLimit(int limit) {
        if (limit < 1 || limit > Limits.MAX_LIMIT) {
            throw new ParcelPathException(400, "invalid_limit",
                    "limit must be an integer between 1 and " + Limits.MAX_LIMIT + ".");
        }
    }

    private static boolean hasCursor(String cursor) {
        return cursor != null && !cursor.isEmpty();
    }

    private static boolean containsControlCharacter(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isISOControl(text.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static ParcelPathException invalidRequest(String message) {
        return new ParcelPathException(400, "invalid_request", message);
    }

    private ParcelState find(String parcelId) {
        requireValidId(parcelId);
        int index = ParcelId.index(parcelId);
        ParcelState[] current = this.states;
        if (index < 1 || index > current.length) {
            throw new ParcelPathException(404, "parcel_not_found", "No parcel with this id exists.");
        }
        return current[index - 1];
    }

    static String formatInstant(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant.truncatedTo(ChronoUnit.SECONDS));
    }

    static EventView toView(TrackingEvent event) {
        return new EventView(event.seq(), event.status().name(), event.location(), event.note(),
                formatInstant(event.occurredAt()));
    }

    // ---------------------------------------------------------------------------------------------- state

    private record Snapshot(Parcel parcel, int eventCount, TrackingEvent last) {
    }

    private record Slice(List<TrackingEvent> items, boolean more) {
    }

    private record Appended(TrackingEvent event, boolean replayed) {
    }

    /** The mutable state of one parcel; every field is guarded by {@link #lock}. */
    private static final class ParcelState {

        private final ReentrantLock lock = new ReentrantLock();
        private final List<TrackingEvent> events;
        /** Idempotency map of this parcel: eventId to seq. */
        private final Map<String, Integer> eventIds = new HashMap<>();
        private Parcel parcel;

        ParcelState(Fixture.Entry entry) {
            this.parcel = entry.parcel();
            this.events = new ArrayList<>(entry.events());
        }

        Snapshot snapshot() {
            lock.lock();
            try {
                return new Snapshot(parcel, events.size(), events.get(events.size() - 1));
            } finally {
                lock.unlock();
            }
        }

        /** Copies up to {@code limit} events whose seq is greater than {@code afterSeq}. */
        Slice slice(int afterSeq, int limit) {
            lock.lock();
            try {
                int size = events.size();
                if (afterSeq >= size) {
                    return new Slice(List.of(), false);
                }
                int to = Math.min(size, afterSeq + limit);
                return new Slice(new ArrayList<>(events.subList(afterSeq, to)), to < size);
            } finally {
                lock.unlock();
            }
        }

        /** Idempotency check, transition rule and append as one atomic step. */
        Appended append(String eventId, ParcelStatus status, String location, String note, Clock clock) {
            lock.lock();
            try {
                Integer existing = eventIds.get(eventId);
                if (existing != null) {
                    TrackingEvent previous = events.get(existing - 1);
                    if (previous.status() == status && previous.location().equals(location)
                            && previous.note().equals(note)) {
                        return new Appended(previous, true);
                    }
                    throw new ParcelPathException(409, "event_id_reused",
                            "This eventId was already used with different content.");
                }
                if (!parcel.status().canBeFollowedBy(status)) {
                    throw new ParcelPathException(409, "invalid_transition",
                            "Status " + status.name() + " cannot follow " + parcel.status().name() + ".");
                }
                // The timestamp is taken under the lock so that seq order and time order always agree.
                Instant at = clock.instant().truncatedTo(ChronoUnit.SECONDS);
                TrackingEvent event = new TrackingEvent(events.size() + 1, status, location, note, at, eventId);
                events.add(event);
                eventIds.put(eventId, event.seq());
                parcel = new Parcel(parcel.id(), status, parcel.origin(), parcel.destination(), parcel.weightGrams(),
                        parcel.courierId(), parcel.createdAt(),
                        status == ParcelStatus.DELIVERED ? null : parcel.estimatedDelivery());
                return new Appended(event, false);
            } finally {
                lock.unlock();
            }
        }
    }
}
