package com.senior.pocketbank.support;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Bounded waiting helpers. Nothing here waits forever; every wait fails the test with a message when it runs out. */
public final class Waits {

    private static final long POLL_MS = 20;

    private Waits() {
    }

    /** Polls {@code condition} every 20 ms until it is true, failing with {@code failure} after {@code limit}. */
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

    /** Waits on a latch for at most 15 seconds; an unchecked failure when it is not opened in time or on interrupt. */
    public static void await(CountDownLatch latch) {
        try {
            if (!latch.await(15, TimeUnit.SECONDS)) {
                throw new IllegalStateException("latch not released within 15 s");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting on a latch", e);
        }
    }
}
