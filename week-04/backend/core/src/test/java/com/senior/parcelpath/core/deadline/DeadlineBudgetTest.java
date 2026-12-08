package com.senior.parcelpath.core.deadline;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the monotonic deadline budget. No sleeps: expiry is awaited by polling with a hard upper bound. */
class DeadlineBudgetTest {

    /** Spins until the budget is expired; fails the test if that takes more than 10 seconds of wall time. */
    private static void awaitExpiry(DeadlineBudget budget) {
        long giveUp = System.nanoTime() + 10_000_000_000L;
        while (!budget.expired()) {
            assertTrue(System.nanoTime() < giveUp, "budget did not expire within 10 s");
            Thread.onSpinWait();
        }
    }

    @Test
    void aLargeBudgetIsFreshAndNotExpired() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(60_000);
        assertEquals(60_000L, budget.totalMs());
        assertFalse(budget.expired());
        long remaining = budget.remainingMs();
        assertTrue(remaining > 0 && remaining <= 60_000L, "remaining " + remaining);
        long timeout = budget.courierTimeoutMs(50);
        assertTrue(timeout >= 1 && timeout <= 60_000L - 50 + 1, "timeout " + timeout);
    }

    @Test
    void remainingNeverIncreases() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(5_000);
        long previous = budget.remainingMs();
        for (int i = 0; i < 1_000; i++) {
            long now = budget.remainingMs();
            assertTrue(now <= previous, "remaining grew from " + previous + " to " + now);
            assertTrue(now >= 0);
            previous = now;
        }
    }

    @Test
    void aTinyBudgetExpiresAndRemainingStaysAtZero() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(2);
        awaitExpiry(budget);
        assertTrue(budget.expired());
        assertEquals(0L, budget.remainingMs());
        for (int i = 0; i < 100; i++) {
            assertEquals(0L, budget.remainingMs());
        }
        assertEquals(2L, budget.totalMs());
    }

    @Test
    void aZeroBudgetIsExpiredImmediately() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(0);
        assertTrue(budget.expired());
        assertEquals(0L, budget.remainingMs());
    }

    @Test
    void courierTimeoutIsAtLeastOneMillisecondEvenWhenSpent() {
        DeadlineBudget tiny = DeadlineBudget.ofMillis(1);
        awaitExpiry(tiny);
        assertEquals(1L, tiny.courierTimeoutMs(50));
        assertEquals(1L, tiny.courierTimeoutMs(0));
        assertEquals(1L, tiny.courierTimeoutMs(10_000));
        // a reserve larger than the whole budget also leaves one millisecond
        assertEquals(1L, DeadlineBudget.ofMillis(30).courierTimeoutMs(50));
    }

    @Test
    void courierTimeoutSubtractsTheReserve() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(60_000);
        long timeout = budget.courierTimeoutMs(1_000);
        assertTrue(timeout >= 58_000 && timeout <= 59_000, "timeout " + timeout);
        assertTrue(budget.courierTimeoutMs(0) >= timeout);
    }

    @Test
    void aNegativeBudgetIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DeadlineBudget.ofMillis(-1));
    }
}
