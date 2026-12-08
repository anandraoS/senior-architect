package com.senior.pocketbank.infrastructure.persistence.memory;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.DemoAccounts;
import com.senior.pocketbank.core.repository.FixtureRepository;

/**
 * Infrastructure (memory adapter): resets the in-memory state to the demo fixture. Registered only when
 * {@code pocketbank.persistence=memory}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryFixtureRepository implements FixtureRepository {

    private final MemoryStore store;

    /**
     * Creates the repository.
     *
     * @param store the shared state and lock
     */
    public MemoryFixtureRepository(MemoryStore store) {
        this.store = store;
    }

    @Override
    public int reset() {
        store.reset();
        return DemoAccounts.fixture().size();
    }
}
