package com.senior.pocketbank.adapter.persistence.memory;

import com.senior.pocketbank.usecase.FixtureGateway;

/** Interface adapter (memory persistence): implements the lab's {@link FixtureGateway} by rebuilding the fixture state. */
public final class MemoryFixtureGateway implements FixtureGateway {

    private final MemoryStore store;

    /**
     * Creates the gateway.
     *
     * @param store the shared in-memory store
     */
    public MemoryFixtureGateway(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void reset() {
        store.reset();
    }
}
