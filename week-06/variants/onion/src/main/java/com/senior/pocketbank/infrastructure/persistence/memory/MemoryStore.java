package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Infrastructure (memory adapter): the shared holder of the in-memory state and its ONE global lock. Every repository read
 * and every unit of work takes the lock (it is reentrant), so a reader can never observe a half-applied transfer and the
 * lock order problem of the JDBC adapter cannot exist here. Registered only when {@code pocketbank.persistence=memory}
 * (the default); the adapter registers itself, so the configuration ring never names an adapter class.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
public class MemoryStore {

    private final ReentrantLock lock = new ReentrantLock();
    private MemoryState state = MemoryState.fixture();

    /**
     * Runs a read or write under the lock.
     *
     * @param work the work, free to use {@link #state()}
     * @param <T>  the result type
     * @return what the work returned
     */
    <T> T locked(Supplier<T> work) {
        lock.lock();
        try {
            return work.get();
        } finally {
            lock.unlock();
        }
    }

    /** The live state; callers must hold the lock (every repository method goes through {@link #locked}). */
    MemoryState state() {
        return state;
    }

    /** Takes the lock for a unit of work; nested units of work are refused. */
    void enterUnitOfWork() {
        if (lock.isHeldByCurrentThread()) {
            throw new IllegalStateException("nested units of work are not supported");
        }
        lock.lock();
    }

    /** Releases the lock taken by {@link #enterUnitOfWork()}. */
    void leaveUnitOfWork() {
        lock.unlock();
    }

    /** An independent copy of the current state (call with the lock held). */
    MemoryState snapshot() {
        return state.copy();
    }

    /** Replaces the state by a snapshot (call with the lock held): the rollback. */
    void restore(MemoryState snapshot) {
        this.state = snapshot;
    }

    /** Replaces the state by the demo fixture and restarts the sequence (takes the lock itself). */
    void reset() {
        locked(() -> {
            this.state = MemoryState.fixture();
            return null;
        });
    }

    /**
     * Tells whether any thread holds the lock (used by tests to prove the lock is released after a failure).
     *
     * @return true while some thread is inside a unit of work or a repository call
     */
    public boolean isLocked() {
        return lock.isLocked();
    }
}
