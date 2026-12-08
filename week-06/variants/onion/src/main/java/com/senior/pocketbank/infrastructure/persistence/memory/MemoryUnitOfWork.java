package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.function.Supplier;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Infrastructure (memory adapter): the {@link UnitOfWork} of the in-memory persistence. It takes the global lock,
 * snapshots ALL state, runs the work and, on any exception, restores the snapshot before rethrowing the same exception.
 * That is the memory equivalent of a database rollback; nothing in the inner rings knows which of the two is active.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryUnitOfWork implements UnitOfWork {

    private final MemoryStore store;

    /**
     * Creates the unit of work.
     *
     * @param store the shared state and lock
     */
    public MemoryUnitOfWork(MemoryStore store) {
        this.store = store;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        store.enterUnitOfWork();
        try {
            MemoryState snapshot = store.snapshot();
            try {
                return work.get();
            } catch (RuntimeException | Error failure) {
                store.restore(snapshot);
                throw failure;
            }
        } finally {
            store.leaveUnitOfWork();
        }
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> work) {
        store.enterUnitOfWork();
        try {
            return work.get();
        } finally {
            store.leaveUnitOfWork();
        }
    }
}
