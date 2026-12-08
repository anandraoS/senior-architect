package com.senior.pocketbank.adapter.persistence.memory;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Interface adapter (memory persistence): the in-memory "database" with its ONE global lock (brief 4.5).
 *
 * <p>A unit of work ({@link #inUnit}) takes the lock, snapshots the whole state, runs, and on any failure swaps the snapshot
 * back in before rethrowing. Because every unit holds the global lock for its whole duration, units never interleave: that
 * is the memory equivalent of ordered row locks, and two opposite transfers cannot deadlock. Reads outside a unit take the
 * same lock briefly, so they never see a half-applied transfer. Nested units are not supported.
 *
 * <p>Cost, stated honestly (known defect 2): a snapshot copies all state, O(state) per unit. Fine for a lab.
 */
public final class MemoryStore {

    private final ReentrantLock lock = new ReentrantLock();
    private MemoryState state = MemoryState.fixture();

    /**
     * Runs the work as one all-or-nothing unit under the global lock.
     *
     * @param work the work
     * @param <T>  result type
     * @return what the work returned
     * @throws IllegalStateException when the calling thread is already inside a unit (nesting is not supported)
     */
    public <T> T inUnit(Supplier<T> work) {
        if (lock.isHeldByCurrentThread()) {
            throw new IllegalStateException("nested units of work are not supported");
        }
        lock.lock();
        try {
            MemoryState snapshot = state.copy();
            try {
                return work.get();
            } catch (RuntimeException | Error failure) {
                state = snapshot; // restore by replacing the reference; the half-changed state is dropped
                throw failure;
            }
        } finally {
            lock.unlock();
        }
    }

    /** Restores the fixture: the two opening accounts, no transfers, no ledger lines, sequence at 0. */
    public void reset() {
        lock.lock();
        try {
            state = MemoryState.fixture();
        } finally {
            lock.unlock();
        }
    }

    /** Runs a read or a single change against the current state under the lock (re-entrant inside a unit). */
    <T> T locked(Function<MemoryState, T> action) {
        lock.lock();
        try {
            return action.apply(state);
        } finally {
            lock.unlock();
        }
    }

    /** True while some thread holds the global lock (used by the tests to prove the lock is released). */
    boolean isLockHeld() {
        return lock.isLocked();
    }
}
