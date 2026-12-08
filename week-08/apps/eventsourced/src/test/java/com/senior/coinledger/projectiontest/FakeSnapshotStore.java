package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Test-local fake of the {@link SnapshotStore} port. */
public final class FakeSnapshotStore implements SnapshotStore {

    private final Map<String, Snapshot> snapshots = new HashMap<>();

    @Override
    public synchronized Optional<Snapshot> find(String memberId) {
        return Optional.ofNullable(snapshots.get(memberId));
    }

    @Override
    public synchronized void save(Snapshot snapshot) {
        snapshots.put(snapshot.memberId(), snapshot);
    }

    @Override
    public synchronized int deleteOne(String memberId) {
        return snapshots.remove(memberId) == null ? 0 : 1;
    }

    @Override
    public synchronized int deleteAll() {
        int n = snapshots.size();
        snapshots.clear();
        return n;
    }

    @Override
    public synchronized void reset() {
        snapshots.clear();
    }
}
