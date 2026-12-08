package com.senior.pocketbank.adapter.out.persistence.memory;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * The shared store object of the memory adapters AND of the memory transaction executor (they cooperate through it):
 * it owns the one global {@link ReentrantLock} and the current {@link MemoryState}.
 *
 * <ul>
 *   <li>{@link #atomically} is the memory "transaction": take the lock, snapshot all state, run the work, and on ANY
 *       exception put the snapshot back (replacing the reference under the lock) and rethrow. Nested units of work are
 *       refused.</li>
 *   <li>{@link #consistently} is the read-only variant: lock, run, unlock, no snapshot.</li>
 *   <li>Writing adapters call {@link #requireUnitOfWork} first: a write outside {@code atomically} would escape the
 *       rollback, so it is refused instead of silently working.</li>
 * </ul>
 * The internals (state accessors) are package-private; only the two public methods are visible to the composition root.
 */
public final class MemoryStore {

    private final ReentrantLock lock = new ReentrantLock();
    private MemoryState state = MemoryState.fixture();

    /**
     * Runs a unit of work with all-or-nothing semantics.
     *
     * @param work the work
     * @param <T>  its result type
     * @return the result of the work
     * @throws IllegalStateException when called inside another unit of work of the same thread
     */
    public <T> T atomically(Supplier<T> work) {
        if (lock.isHeldByCurrentThread()) {
            throw new IllegalStateException("nested units of work are not supported");
        }
        lock.lock();
        try {
            MemoryState snapshot = state.copy();
            try {
                return work.get();
            } catch (RuntimeException | Error failure) {
                state = snapshot;
                throw failure;
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Runs a read-only piece of work under the global lock, so that it sees a state between two transfers.
     *
     * @param work the work
     * @param <T>  its result type
     * @return the result of the work
     */
    public <T> T consistently(Supplier<T> work) {
        lock.lock();
        try {
            return work.get();
        } finally {
            lock.unlock();
        }
    }

    /** The current state; callers must hold the lock (through {@code atomically} or {@code locked}). */
    MemoryState state() {
        return state;
    }

    /** Replaces the whole state (reset); only valid inside a unit of work. */
    void replaceState(MemoryState replacement) {
        requireUnitOfWork();
        state = replacement;
    }

    /** Runs a read under the lock (re-entrant, so it also works inside a unit of work). */
    <T> T locked(Supplier<T> read) {
        return consistently(read);
    }

    /** Refuses a write that happens outside a unit of work. */
    void requireUnitOfWork() {
        if (!lock.isHeldByCurrentThread()) {
            throw new IllegalStateException("a write needs an open unit of work");
        }
    }
}
