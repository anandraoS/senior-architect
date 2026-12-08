package com.senior.payplay.support;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Bounded polling for ASYNCHRONOUS effects (a webhook confirmation, a counter written by another thread). */
public final class Waits {

    private static final long POLL_MS = 25;

    private Waits() {
    }

    /**
     * Polls {@code condition} every 25 ms until it is true and fails with {@code failure} after {@code limitMs}. The sleep waits
     * for an asynchronous effect that has no completion signal the test could block on.
     *
     * @param limitMs   the bound in milliseconds
     * @param condition the condition to reach
     * @param failure   message supplier for the failure
     */
    public static void until(long limitMs, BooleanSupplier condition, Supplier<String> failure) {
        long deadline = System.nanoTime() + limitMs * 1_000_000L;
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() >= deadline) {
                throw new AssertionError("condition not reached within " + limitMs + " ms: " + failure.get());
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
