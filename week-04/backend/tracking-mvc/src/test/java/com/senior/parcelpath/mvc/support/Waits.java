package com.senior.parcelpath.mvc.support;

import java.time.Duration;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Bounded polling for ASYNCHRONOUS effects (a cancellation reaching a downstream, a counter updated by another thread). */
public final class Waits {

    private static final long POLL_MS = 50;

    private Waits() {
    }

    /**
     * Polls {@code condition} every 50 ms until it is true and fails with {@code failure} after {@code limit}. The sleep waits
     * for an asynchronous effect that has no completion signal the test could block on.
     */
    public static void until(Duration limit, BooleanSupplier condition, Supplier<String> failure) {
        long deadline = System.nanoTime() + limit.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() >= deadline) {
                throw new AssertionError("condition not reached within " + limit.toMillis() + " ms: " + failure.get());
            }
            try {
                Thread.sleep(POLL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while polling", e);
            }
        }
    }

    /** Milliseconds since {@code startNanos} (a {@link System#nanoTime()} reading). */
    public static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
