package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.LedgerRepository;

/**
 * Infrastructure (memory adapter): implements the domain ring's {@link LedgerRepository} over one append-only list.
 * Registered only when {@code pocketbank.persistence=memory}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryLedgerRepository implements LedgerRepository {

    private final MemoryStore store;

    /**
     * Creates the repository.
     *
     * @param store the shared state and lock
     */
    public MemoryLedgerRepository(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void append(LedgerEntry entry) {
        store.locked(() -> store.state().ledger.add(entry));
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return store.locked(() -> store.state().ledger.stream()
                .filter(entry -> entry.accountId().equals(accountId))
                .toList());
    }

    @Override
    public long count() {
        return store.locked(() -> (long) store.state().ledger.size());
    }
}
