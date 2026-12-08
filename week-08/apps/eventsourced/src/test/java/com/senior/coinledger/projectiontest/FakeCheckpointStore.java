package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.port.CheckpointStore;

import java.util.HashMap;
import java.util.Map;

/** Test-local fake of the {@link CheckpointStore} port. */
public final class FakeCheckpointStore implements CheckpointStore {

    private final Map<String, Long> positions = new HashMap<>();

    @Override
    public synchronized long get(String name) {
        return positions.getOrDefault(name, 0L);
    }

    @Override
    public synchronized void set(String name, long position) {
        positions.put(name, position);
    }

    @Override
    public synchronized void reset() {
        positions.clear();
    }
}
