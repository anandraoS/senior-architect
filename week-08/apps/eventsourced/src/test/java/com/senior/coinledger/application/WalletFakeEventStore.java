package com.senior.coinledger.application;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletRules;

/**
 * Test-local fake of the event store port (a plain list, one lock). The production in-memory store belongs to another
 * author; this fake exists so the application plain tests do not depend on it. It follows the port rules: Duplicate is
 * answered before Conflict, positions are global from 1, versions are contiguous per member. Not final: tests subclass it
 * to inject conflicts or to spy on reads. The seed helpers append straight to the log, bypassing the handler.
 */
class WalletFakeEventStore implements EventStore {

    /** A fixed clock shared by the application plain tests. */
    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-01T00:00:05Z"), ZoneOffset.UTC);

    private final Clock clock;
    private final EventSerde serde = new EventSerde();
    private final List<StoredEvent> log = new ArrayList<>();

    WalletFakeEventStore() {
        this(CLOCK);
    }

    WalletFakeEventStore(Clock clock) {
        this.clock = clock;
    }

    /** Appends a current-schema PointsEarned at the member's next version. */
    StoredEvent seedEarned(String memberId, long points, String commandId) {
        return seed(memberId, serde.toNew(new PointsEarned(points, WalletRules.DEFAULT_REASON), commandId));
    }

    /** Appends a current-schema PointsRedeemed at the member's next version (no balance check). */
    StoredEvent seedRedeemed(String memberId, long points, String commandId) {
        return seed(memberId, serde.toNew(new PointsRedeemed(points, WalletRules.DEFAULT_REASON), commandId));
    }

    /** Appends a legacy (schema 1) event at the member's next version. */
    StoredEvent seedLegacy(String memberId, String type, long amount, String commandId) {
        return seed(memberId, serde.legacy(type, amount, commandId));
    }

    private StoredEvent seed(String memberId, NewEvent event) {
        AppendOutcome outcome = doAppend(memberId, currentVersion(memberId), event);
        if (outcome instanceof AppendOutcome.Appended appended) {
            return appended.event();
        }
        throw new IllegalStateException("seed was not appended: " + outcome);
    }

    @Override
    public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
        return doAppend(memberId, expectedVersion, event);
    }

    private synchronized AppendOutcome doAppend(String memberId, int expectedVersion, NewEvent event) {
        Optional<StoredEvent> same = lookup(memberId, event.commandId());
        if (same.isPresent()) {
            return new AppendOutcome.Duplicate(same.get());
        }
        int actual = currentVersion(memberId);
        if (actual != expectedVersion) {
            return new AppendOutcome.Conflict(actual);
        }
        long position = log.size() + 1L;
        StoredEvent stored = new StoredEvent(position, StoredEvent.eventIdFor(position), memberId, actual + 1,
                event.schemaVersion(), event.type(), event.payload(), event.commandId(), StoredEvent.recordedAtNow(clock));
        log.add(stored);
        return new AppendOutcome.Appended(stored);
    }

    private Optional<StoredEvent> lookup(String memberId, String commandId) {
        for (StoredEvent e : log) {
            if (e.memberId().equals(memberId) && e.commandId().equals(commandId)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    @Override
    public synchronized Optional<StoredEvent> findByCommand(String memberId, String commandId) {
        return lookup(memberId, commandId);
    }

    @Override
    public synchronized List<StoredEvent> loadStream(String memberId, int afterVersion) {
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : log) {
            if (e.memberId().equals(memberId) && e.version() > afterVersion) {
                out.add(e);
            }
        }
        return out;
    }

    @Override
    public synchronized int currentVersion(String memberId) {
        int version = 0;
        for (StoredEvent e : log) {
            if (e.memberId().equals(memberId)) {
                version = Math.max(version, e.version());
            }
        }
        return version;
    }

    @Override
    public synchronized List<StoredEvent> readAfter(long position, int limit) {
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : log) {
            if (e.position() > position && out.size() < limit) {
                out.add(e);
            }
        }
        return out;
    }

    @Override
    public synchronized long headPosition() {
        return log.size();
    }

    @Override
    public synchronized Optional<StoredEvent> findByEventId(String eventId) {
        for (StoredEvent e : log) {
            if (e.eventId().equals(eventId)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    @Override
    public synchronized List<String> memberIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (StoredEvent e : log) {
            ids.add(e.memberId());
        }
        return new ArrayList<>(ids);
    }

    @Override
    public synchronized List<StoredEvent> recent(String memberOrNull, int limit) {
        List<StoredEvent> matching = new ArrayList<>();
        for (StoredEvent e : log) {
            if (memberOrNull == null || e.memberId().equals(memberOrNull)) {
                matching.add(e);
            }
        }
        int from = Math.max(0, matching.size() - limit);
        return new ArrayList<>(matching.subList(from, matching.size()));
    }

    @Override
    public synchronized void reset() {
        log.clear();
    }
}
