package com.senior.pocketbank.adapter.persistence.memory;

import java.util.function.Supplier;

import com.senior.pocketbank.usecase.TransactionBoundary;

/**
 * Interface adapter (memory persistence): implements the use-case ring's {@link TransactionBoundary} with the store's
 * snapshot-and-restore unit of work. The use case that calls it is the same class that runs over JDBC.
 */
public final class MemoryTransactionBoundary implements TransactionBoundary {

    private final MemoryStore store;

    /**
     * Creates the boundary.
     *
     * @param store the shared in-memory store
     */
    public MemoryTransactionBoundary(MemoryStore store) {
        this.store = store;
    }

    @Override
    public <T> T execute(Supplier<T> work) {
        return store.inUnit(work);
    }
}
