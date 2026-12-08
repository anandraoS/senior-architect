package com.senior.payplay.core;

import java.util.function.BooleanSupplier;

/** Bounded polling for conditions that another thread makes true; never a fixed sleep. */
final class Waits {

    private Waits() {
    }

    /** Polls every 5 ms until the condition holds or the timeout is over; returns the last evaluation. */
    static boolean until(BooleanSupplier condition, long timeoutMs) {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            try {
                Thread.sleep(5); // poll interval, bounded by the deadline above
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return condition.getAsBoolean();
            }
        }
        return condition.getAsBoolean();
    }
}
