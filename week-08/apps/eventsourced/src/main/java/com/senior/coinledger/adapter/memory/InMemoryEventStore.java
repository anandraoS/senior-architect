package com.senior.coinledger.adapter.memory;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoredEvent;

/**
 * Adapter (in-memory) for the {@link EventStore} port: the append-only log of every member's events, kept in a list.
 *
 * <p>Semantics that the PostgreSQL adapter must reproduce: positions are global, start at 1 and have no gaps; versions
 * are contiguous per member from 1; {@code append} answers {@code Duplicate} before it answers {@code Conflict}; the
 * event id is {@code EV-} plus the position padded to six digits; {@code recordedAt} is the clock instant truncated to
 * seconds in ISO-8601. One lock guards the whole store, so the check-then-append sequence is atomic (the in-memory
 * equivalent of the unique constraints plus the advisory lock of the jdbc adapter). No sleeps, fully deterministic.
 *
 * <p>Constructor shape: {@code new InMemoryEventStore(Clock)}.
 */
public final class InMemoryEventStore implements EventStore {

    private final Clock clock;
    private final Object lock = new Object();
    /** Every event in position order: the event at index i has position i + 1. */
    private final List<StoredEvent> log = new ArrayList<>();
    /** Events of one member in version order: the event at index i has version i + 1. */
    private final Map<String, List<StoredEvent>> streams = new HashMap<>();
    /** The dedupe index: member, then command id. */
    private final Map<String, Map<String, StoredEvent>> commands = new HashMap<>();
    private final Map<String, StoredEvent> byEventId = new HashMap<>();

    /**
     * Creates an empty store.
     *
     * @param clock the clock that stamps {@code recordedAt}
     */
    public InMemoryEventStore(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(event, "event");
        synchronized (lock) {
            Map<String, StoredEvent> memberCommands = commands.get(memberId);
            if (memberCommands != null) {
                StoredEvent existing = memberCommands.get(event.commandId());
                if (existing != null) {
                    // The duplicate check comes first: a retried command must be recognised even when the stream moved on.
                    return new AppendOutcome.Duplicate(existing);
                }
            }
            int actual = versionOf(memberId);
            if (actual != expectedVersion) {
                return new AppendOutcome.Conflict(actual);
            }
            long position = log.size() + 1L;
            StoredEvent stored = new StoredEvent(position, eventId(position), memberId, actual + 1, event.schemaVersion(),
                    event.type(), event.payload(), event.commandId(), now());
            log.add(stored);
            streams.computeIfAbsent(memberId, key -> new ArrayList<>()).add(stored);
            commands.computeIfAbsent(memberId, key -> new HashMap<>()).put(event.commandId(), stored);
            byEventId.put(stored.eventId(), stored);
            return new AppendOutcome.Appended(stored);
        }
    }

    @Override
    public Optional<StoredEvent> findByCommand(String memberId, String commandId) {
        synchronized (lock) {
            Map<String, StoredEvent> memberCommands = commands.get(memberId);
            return memberCommands == null ? Optional.empty() : Optional.ofNullable(memberCommands.get(commandId));
        }
    }

    @Override
    public List<StoredEvent> loadStream(String memberId, int afterVersion) {
        synchronized (lock) {
            List<StoredEvent> stream = streams.get(memberId);
            if (stream == null) {
                return List.of();
            }
            int from = Math.max(afterVersion, 0);
            if (from >= stream.size()) {
                return List.of();
            }
            // Version v lives at index v - 1, so versions greater than afterVersion start at index afterVersion.
            return List.copyOf(stream.subList(from, stream.size()));
        }
    }

    @Override
    public int currentVersion(String memberId) {
        synchronized (lock) {
            return versionOf(memberId);
        }
    }

    @Override
    public List<StoredEvent> readAfter(long position, int limit) {
        synchronized (lock) {
            if (limit <= 0) {
                return List.of();
            }
            int from = (int) Math.max(Math.min(position, log.size()), 0L);
            int to = (int) Math.min((long) from + limit, log.size());
            // Position p lives at index p - 1, so positions greater than `position` start at index `position`.
            return List.copyOf(log.subList(from, to));
        }
    }

    @Override
    public long headPosition() {
        synchronized (lock) {
            return log.size();
        }
    }

    @Override
    public Optional<StoredEvent> findByEventId(String eventId) {
        synchronized (lock) {
            return Optional.ofNullable(byEventId.get(eventId));
        }
    }

    @Override
    public List<String> memberIds() {
        synchronized (lock) {
            List<String> ids = new ArrayList<>(streams.keySet());
            ids.sort(InMemoryEventStore::compareMembers);
            return List.copyOf(ids);
        }
    }

    @Override
    public List<StoredEvent> recent(String memberOrNull, int limit) {
        synchronized (lock) {
            if (limit <= 0) {
                return List.of();
            }
            List<StoredEvent> source = memberOrNull == null ? log : streams.getOrDefault(memberOrNull, List.of());
            int from = Math.max(source.size() - limit, 0);
            return List.copyOf(source.subList(from, source.size()));
        }
    }

    @Override
    public void reset() {
        synchronized (lock) {
            log.clear();
            streams.clear();
            commands.clear();
            byEventId.clear();
        }
    }

    private int versionOf(String memberId) {
        List<StoredEvent> stream = streams.get(memberId);
        return stream == null ? 0 : stream.size();
    }

    private String now() {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }

    private static String eventId(long position) {
        // Locale.ROOT: the default locale could print non-ASCII digits.
        return String.format(Locale.ROOT, "EV-%06d", position);
    }

    /** Sorts member ids by their numeric part first, then as text; ids without a numeric part sort last. */
    private static int compareMembers(String a, String b) {
        int byNumber = Long.compare(numericPart(a), numericPart(b));
        return byNumber != 0 ? byNumber : a.compareTo(b);
    }

    private static long numericPart(String memberId) {
        if (memberId.length() > 1 && memberId.charAt(0) == 'M') {
            try {
                return Long.parseLong(memberId.substring(1));
            } catch (NumberFormatException e) {
                return Long.MAX_VALUE;
            }
        }
        return Long.MAX_VALUE;
    }
}
