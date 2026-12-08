package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.application.port.out.FixturePort;

/** Driven adapter (memory) implementing {@link FixturePort}: replaces the whole state with a fresh fixture. */
public final class MemoryFixtureAdapter implements FixturePort {

    private final MemoryStore store;

    /**
     * Creates the adapter.
     *
     * @param store the shared store
     */
    public MemoryFixtureAdapter(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void resetToFixture() {
        store.replaceState(MemoryState.fixture());
    }
}
