package com.senior.coinledger.adapter.memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;

/**
 * Adapter (in-memory) for the {@link SnapshotStore} port: at most one snapshot per member, replaced on every save.
 * A snapshot is an optimisation only; losing it (a lab reset, a delete) never changes an answer, only the cost of
 * loading. One lock guards the map.
 *
 * <p>Constructor shape: {@code new InMemorySnapshotStore()}.
 */
public final class InMemorySnapshotStore implements SnapshotStore {

    private final Object lock = new Object();
    private final Map<String, Snapshot> snapshots = new HashMap<>();

    @Override
    public Optional<Snapshot> find(String memberId) {
        synchronized (lock) {
            return Optional.ofNullable(snapshots.get(memberId));
        }
    }

    @Override
    public void save(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        synchronized (lock) {
            snapshots.put(snapshot.memberId(), snapshot);
        }
    }

    @Override
    public int deleteOne(String memberId) {
        synchronized (lock) {
            return snapshots.remove(memberId) == null ? 0 : 1;
        }
    }

    @Override
    public int deleteAll() {
        synchronized (lock) {
            int count = snapshots.size();
            snapshots.clear();
            return count;
        }
    }

    @Override
    public void reset() {
        deleteAll();
    }
}
