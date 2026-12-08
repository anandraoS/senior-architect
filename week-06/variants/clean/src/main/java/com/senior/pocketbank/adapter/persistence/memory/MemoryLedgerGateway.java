package com.senior.pocketbank.adapter.persistence.memory;

import java.util.List;

import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.usecase.LedgerGateway;

/** Interface adapter (memory persistence): implements {@link LedgerGateway}; lines keep the order they were written in. */
public final class MemoryLedgerGateway implements LedgerGateway {

    private final MemoryStore store;

    /**
     * Creates the gateway.
     *
     * @param store the shared in-memory store
     */
    public MemoryLedgerGateway(MemoryStore store) {
        this.store = store;
    }

    @Override
    public void append(LedgerEntry entry) {
        store.locked(state -> state.ledger.add(entry));
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return store.locked(state -> state.ledger.stream().filter(entry -> entry.accountId().equals(accountId)).toList());
    }

    @Override
    public long countEntries() {
        return store.locked(state -> (long) state.ledger.size());
    }
}
