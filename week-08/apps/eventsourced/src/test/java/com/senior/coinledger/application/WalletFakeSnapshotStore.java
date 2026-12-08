package com.senior.coinledger.application;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoreException;

/**
 * Test-local fake of the snapshot store port, with switches to make saving or finding fail (to prove that a snapshot is an
 * optimisation that never fails a command or a read).
 */
final class WalletFakeSnapshotStore implements SnapshotStore {

    private final Map<String, Snapshot> rows = new HashMap<>();
    boolean failSaves;
    boolean failFinds;
    int saveCalls;

    @Override
    public synchronized Optional<Snapshot> find(String memberId) {
        if (failFinds) {
            throw new StoreException("snapshot find failed");
        }
        return Optional.ofNullable(rows.get(memberId));
    }

    @Override
    public synchronized void save(Snapshot snapshot) {
        saveCalls++;
        if (failSaves) {
            throw new StoreException("snapshot save failed");
        }
        rows.put(snapshot.memberId(), snapshot);
    }

    @Override
    public synchronized int deleteOne(String memberId) {
        return rows.remove(memberId) == null ? 0 : 1;
    }

    @Override
    public synchronized int deleteAll() {
        int n = rows.size();
        rows.clear();
        return n;
    }

    @Override
    public synchronized void reset() {
        rows.clear();
    }
}
