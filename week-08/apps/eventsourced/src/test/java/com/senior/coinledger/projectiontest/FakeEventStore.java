package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Test-local fake of the {@link EventStore} port for the projection and reconciliation tests.
 *
 * <p>Events are added with the {@code put*} helpers (the projector tests never need the real append
 * decision, so {@link #append} is deliberately unsupported). Positions are global from 1, eventIds are
 * "EV-" plus six digits, every operation is synchronized so the worker-thread test is safe.
 */
public final class FakeEventStore implements EventStore {

    /** A fixed, parseable timestamp for every stored event. */
    public static final String RECORDED_AT = "2026-01-01T00:00:00Z";

    private final List<StoredEvent> all = new ArrayList<>();
    private int readFailuresLeft;
    private Runnable readHook;

    /** Stores a raw event at an explicit version (tests use this to create gaps and duplicates). */
    public synchronized StoredEvent putRaw(String memberId, int version, int schemaVersion, String type,
                                           String payload, String commandId) {
        long position = all.size() + 1L;
        StoredEvent event = new StoredEvent(position, StoredEvent.eventIdFor(position), memberId, version,
                schemaVersion, type, payload, commandId, RECORDED_AT);
        all.add(event);
        return event;
    }

    /** Stores a current-schema PointsEarned at the member's next version. */
    public synchronized StoredEvent putEarned(String memberId, long points, String reason) {
        int version = currentVersion(memberId) + 1;
        return putRaw(memberId, version, 2, "PointsEarned",
                "{\"points\":" + points + ",\"reason\":\"" + reason + "\"}", "c-" + version);
    }

    /** Stores a current-schema PointsRedeemed at the member's next version. */
    public synchronized StoredEvent putRedeemed(String memberId, long points, String reason) {
        int version = currentVersion(memberId) + 1;
        return putRaw(memberId, version, 2, "PointsRedeemed",
                "{\"points\":" + points + ",\"reason\":\"" + reason + "\"}", "c-" + version);
    }

    /** Stores a legacy (schema 1) PointsEarned: payload {"points":N}. */
    public synchronized StoredEvent putLegacyEarned(String memberId, long points) {
        int version = currentVersion(memberId) + 1;
        return putRaw(memberId, version, 1, "PointsEarned", "{\"points\":" + points + "}", "legacy-" + version);
    }

    /** Stores a legacy (schema 1) PointsRedeemed: payload {"amount":N}. */
    public synchronized StoredEvent putLegacyRedeemed(String memberId, long amount) {
        int version = currentVersion(memberId) + 1;
        return putRaw(memberId, version, 1, "PointsRedeemed", "{\"amount\":" + amount + "}", "legacy-" + version);
    }

    /** Makes the next {@code times} calls of {@link #readAfter} throw a StoreException. */
    public synchronized void failNextReads(int times) {
        readFailuresLeft = times;
    }

    /**
     * Installs a hook that runs at the start of every {@link #readAfter} call, on the calling thread and while the
     * store's monitor is held (so it must only wait on latches, never call the store). Pass null to remove it.
     */
    public synchronized void onReadAfter(Runnable hook) {
        readHook = hook;
    }

    @Override
    public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
        throw new UnsupportedOperationException("not used by the projection tests: use the put* helpers");
    }

    @Override
    public synchronized Optional<StoredEvent> findByCommand(String memberId, String commandId) {
        return all.stream()
                .filter(e -> e.memberId().equals(memberId) && e.commandId().equals(commandId))
                .findFirst();
    }

    @Override
    public synchronized List<StoredEvent> loadStream(String memberId, int afterVersion) {
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : all) {
            if (e.memberId().equals(memberId) && e.version() > afterVersion) {
                out.add(e);
            }
        }
        out.sort((a, b) -> Integer.compare(a.version(), b.version()));
        return out;
    }

    @Override
    public synchronized int currentVersion(String memberId) {
        int max = 0;
        for (StoredEvent e : all) {
            if (e.memberId().equals(memberId)) {
                max = Math.max(max, e.version());
            }
        }
        return max;
    }

    @Override
    public synchronized List<StoredEvent> readAfter(long position, int limit) {
        if (readHook != null) {
            readHook.run();
        }
        if (readFailuresLeft > 0) {
            readFailuresLeft--;
            throw new StoreException("simulated read failure");
        }
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : all) {
            if (e.position() > position && out.size() < limit) {
                out.add(e);
            }
        }
        return out;
    }

    @Override
    public synchronized long headPosition() {
        return all.isEmpty() ? 0L : all.get(all.size() - 1).position();
    }

    @Override
    public synchronized Optional<StoredEvent> findByEventId(String eventId) {
        return all.stream().filter(e -> e.eventId().equals(eventId)).findFirst();
    }

    @Override
    public synchronized List<String> memberIds() {
        TreeSet<String> ids = new TreeSet<>();
        for (StoredEvent e : all) {
            ids.add(e.memberId());
        }
        return new ArrayList<>(ids);
    }

    @Override
    public synchronized List<StoredEvent> recent(String memberOrNull, int limit) {
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : all) {
            if (memberOrNull == null || e.memberId().equals(memberOrNull)) {
                out.add(e);
            }
        }
        int from = Math.max(0, out.size() - limit);
        return new ArrayList<>(out.subList(from, out.size()));
    }

    @Override
    public synchronized void reset() {
        all.clear();
        readFailuresLeft = 0;
    }
}
