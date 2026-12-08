package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.domain.LedgerEntry;

import java.util.List;

/** Driven adapter (memory) implementing {@link LedgerPort}: one append-only list inside the shared state. */
public final class MemoryLedgerAdapter implements LedgerPort {

    private final MemoryStore store;

    /**
     * Creates the adapter.
     *
     * @param store the shared store
     */
    public MemoryLedgerAdapter(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void append(LedgerEntry entry) {
        store.requireUnitOfWork();
        store.state().ledger.add(entry);
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return store.locked(() -> store.state().ledger.stream()
                .filter(entry -> entry.accountId().equals(accountId))
                .toList());
    }

    @Override
    public long countEntries() {
        return store.locked(() -> (long) store.state().ledger.size());
    }
}
