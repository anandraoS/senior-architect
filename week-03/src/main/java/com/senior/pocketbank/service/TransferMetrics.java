package com.senior.pocketbank.service;

import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Component;

import com.senior.pocketbank.domain.RetryableTransferException;

/**
 * Process-wide transfer counters (lock-free {@link AtomicLong}s). They are evidence for the scenarios, not a metrics system:
 * they reset on {@code POST /admin/stats/reset} and when the process restarts.
 *
 * <ul>
 *   <li>{@code attempts}: every call of the engine, including retries;</li>
 *   <li>{@code committed}: transfers that moved money; {@code replayed}: answered from a known idempotency key;</li>
 *   <li>{@code retries}: attempts that were scheduled again after a retryable failure;</li>
 *   <li>one counter per retryable kind; {@code exhausted}: retry budget used up (503 try_again);</li>
 *   <li>{@code insufficientFunds}, {@code injectedFailures}: terminal business and lab outcomes.</li>
 * </ul>
 */
@Component
public class TransferMetrics {

    /** Immutable view in the exact JSON field order of {@code GET /admin/stats}. */
    public record Snapshot(
            long attempts, long committed, long replayed, long retries, long insufficientFunds, long serializationFailures,
            long deadlocks, long versionConflicts, long lockTimeouts, long mongoTransient, long exhausted,
            long injectedFailures) {
    }

    private final AtomicLong attempts = new AtomicLong();
    private final AtomicLong committed = new AtomicLong();
    private final AtomicLong replayed = new AtomicLong();
    private final AtomicLong retries = new AtomicLong();
    private final AtomicLong insufficientFunds = new AtomicLong();
    private final AtomicLong serializationFailures = new AtomicLong();
    private final AtomicLong deadlocks = new AtomicLong();
    private final AtomicLong versionConflicts = new AtomicLong();
    private final AtomicLong lockTimeouts = new AtomicLong();
    private final AtomicLong mongoTransient = new AtomicLong();
    private final AtomicLong exhausted = new AtomicLong();
    private final AtomicLong injectedFailures = new AtomicLong();

    void attempt() {
        attempts.incrementAndGet();
    }

    void committed() {
        committed.incrementAndGet();
    }

    void replayed() {
        replayed.incrementAndGet();
    }

    void retry() {
        retries.incrementAndGet();
    }

    void insufficientFunds() {
        insufficientFunds.incrementAndGet();
    }

    void injectedFailure() {
        injectedFailures.incrementAndGet();
    }

    void exhausted() {
        exhausted.incrementAndGet();
    }

    /** Counts one retryable failure under its kind. */
    void retryable(RetryableTransferException.Kind kind) {
        switch (kind) {
            case SERIALIZATION -> serializationFailures.incrementAndGet();
            case DEADLOCK -> deadlocks.incrementAndGet();
            case VERSION_CONFLICT -> versionConflicts.incrementAndGet();
            case LOCK_TIMEOUT -> lockTimeouts.incrementAndGet();
            case MONGO_TRANSIENT -> mongoTransient.incrementAndGet();
        }
    }

    public Snapshot snapshot() {
        return new Snapshot(
                attempts.get(), committed.get(), replayed.get(), retries.get(), insufficientFunds.get(),
                serializationFailures.get(), deadlocks.get(), versionConflicts.get(), lockTimeouts.get(),
                mongoTransient.get(), exhausted.get(), injectedFailures.get());
    }

    /** Zeroes every counter. */
    public void reset() {
        attempts.set(0L);
        committed.set(0L);
        replayed.set(0L);
        retries.set(0L);
        insufficientFunds.set(0L);
        serializationFailures.set(0L);
        deadlocks.set(0L);
        versionConflicts.set(0L);
        lockTimeouts.set(0L);
        mongoTransient.set(0L);
        exhausted.set(0L);
        injectedFailures.set(0L);
    }
}
