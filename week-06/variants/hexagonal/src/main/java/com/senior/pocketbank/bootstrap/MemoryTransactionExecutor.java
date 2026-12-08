package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.out.persistence.memory.MemoryStore;

import java.util.function.Supplier;

/**
 * {@link TransactionExecutor} for the memory adapters. It cooperates with them through the shared {@link MemoryStore}:
 * a write transaction is {@link MemoryStore#atomically} (global lock, snapshot, restore on any exception), a read-only
 * transaction is {@link MemoryStore#consistently} (global lock, no snapshot). No framework class is involved.
 */
public final class MemoryTransactionExecutor implements TransactionExecutor {

    private final MemoryStore store;

    /**
     * Creates the executor.
     *
     * @param store the store shared with the memory adapters
     */
    public MemoryTransactionExecutor(MemoryStore store) {
        this.store = store;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return store.atomically(work);
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> work) {
        return store.consistently(work);
    }
}
