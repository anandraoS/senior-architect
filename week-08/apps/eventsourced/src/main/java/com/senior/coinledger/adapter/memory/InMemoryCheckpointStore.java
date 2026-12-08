package com.senior.coinledger.adapter.memory;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import com.senior.coinledger.application.port.CheckpointStore;

/**
 * Adapter (in-memory) for the {@link CheckpointStore} port: the position up to which a named projector has processed
 * the event log. The checkpoint belongs to the read side: it is cleared together with the read model on a rebuild.
 * One lock guards the map.
 *
 * <p>Constructor shape: {@code new InMemoryCheckpointStore()}.
 */
public final class InMemoryCheckpointStore implements CheckpointStore {

    private final Object lock = new Object();
    private final Map<String, Long> positions = new HashMap<>();

    @Override
    public long get(String name) {
        synchronized (lock) {
            return positions.getOrDefault(name, 0L);
        }
    }

    @Override
    public void set(String name, long position) {
        Objects.requireNonNull(name, "name");
        synchronized (lock) {
            positions.put(name, position);
        }
    }

    @Override
    public void reset() {
        synchronized (lock) {
            positions.clear();
        }
    }
}
