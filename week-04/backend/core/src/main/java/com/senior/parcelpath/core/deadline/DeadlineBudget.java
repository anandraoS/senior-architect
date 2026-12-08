package com.senior.parcelpath.core.deadline;

/**
 * A time budget that starts running when it is created and is measured with the monotonic clock
 * ({@link System#nanoTime()}), so wall-clock jumps cannot stretch or shrink it.
 *
 * <p>The budget is spent from the outside inwards: a handler creates it with the client's deadline, and every
 * downstream call receives only what is left ({@link #courierTimeoutMs(long)}), which is how a deadline propagates.</p>
 */
public final class DeadlineBudget {

    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final long totalMs;
    private final long startNanos;

    private DeadlineBudget(long totalMs, long startNanos) {
        this.totalMs = totalMs;
        this.startNanos = startNanos;
    }

    /**
     * Starts a budget now.
     *
     * @param totalMs the total budget in milliseconds, not negative
     * @return the running budget
     */
    public static DeadlineBudget ofMillis(long totalMs) {
        if (totalMs < 0) {
            throw new IllegalArgumentException("totalMs must not be negative");
        }
        return new DeadlineBudget(totalMs, System.nanoTime());
    }

    /** Returns the total budget in milliseconds. */
    public long totalMs() {
        return totalMs;
    }

    /**
     * Returns the milliseconds left, rounded up so that a budget that has not yet expired reports at least 1.
     *
     * @return the remaining milliseconds, never negative
     */
    public long remainingMs() {
        long remainingNanos = totalMs * NANOS_PER_MILLI - (System.nanoTime() - startNanos);
        if (remainingNanos <= 0) {
            return 0;
        }
        return (remainingNanos + NANOS_PER_MILLI - 1) / NANOS_PER_MILLI;
    }

    /** Tells whether the whole budget has been spent. */
    public boolean expired() {
        return remainingMs() == 0;
    }

    /**
     * Returns the timeout to give the courier call: what is left minus a reserve for the work around the call, but
     * never less than one millisecond (a zero timeout would mean "no timeout" for some clients).
     *
     * @param reserveMs milliseconds kept back, for example {@code Limits.RESERVE_MS}
     * @return {@code max(1, remainingMs - reserveMs)}
     */
    public long courierTimeoutMs(long reserveMs) {
        return Math.max(1L, remainingMs() - reserveMs);
    }
}
