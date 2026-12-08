package com.senior.pocketbank.service;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Pure arithmetic of the retry policy: exponential backoff ceiling with full jitter. Static and free of Spring so tests can call
 * it directly.
 *
 * <p>Full jitter: the wait before the next attempt is a uniform random number in {@code [0, ceiling]} where
 * {@code ceiling = min(maxMs, baseMs * 2^(attempt-1))}. Randomising the whole interval (not just adding a little noise) spreads
 * competing transactions apart, which is what breaks a retry storm on a hot row.
 */
public final class RetryPolicy {

    private RetryPolicy() {
    }

    /**
     * {@code min(maxMs, baseMs * 2^(attempt-1))} without overflow.
     *
     * @param attempt the attempt that just failed, starting at 1
     * @throws IllegalArgumentException when {@code attempt < 1}
     */
    public static long backoffCeilingMs(int attempt, long baseMs, long maxMs) {
        if (attempt < 1) {
            throw new IllegalArgumentException("attempt must be >= 1, was " + attempt);
        }
        if (baseMs <= 0L || maxMs <= 0L) {
            return 0L;
        }
        long ceiling = Math.min(baseMs, maxMs);
        for (int i = 1; i < attempt && ceiling < maxMs; i++) {
            // doubling would reach or pass maxMs: stop at maxMs instead of risking overflow
            ceiling = ceiling > maxMs / 2L ? maxMs : ceiling * 2L;
        }
        return Math.min(ceiling, maxMs);
    }

    /** Uniform random number between 0 and {@code ceilingMs}, both inclusive. */
    public static long jitterMs(long ceilingMs) {
        if (ceilingMs <= 0L) {
            return 0L;
        }
        if (ceilingMs == Long.MAX_VALUE) {
            return ThreadLocalRandom.current().nextLong(Long.MAX_VALUE);
        }
        return ThreadLocalRandom.current().nextLong(0L, ceilingMs + 1L);
    }
}
