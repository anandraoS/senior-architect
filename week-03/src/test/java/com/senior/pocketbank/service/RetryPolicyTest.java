package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pure unit tests (no Spring, no database) of the full-jitter backoff arithmetic: ceiling =
 * {@code min(max, base * 2^(attempt-1))}, jitter = a value in {@code [0, ceiling]}. The test is in the same package as
 * {@link RetryPolicy} so it works whether the helpers are public or package-private.
 */
class RetryPolicyTest {

    private static final long BASE = 10;
    private static final long MAX = 200;

    @Test
    void attemptOneCeilingEqualsTheBaseBackoff() {
        // Proves: the first retry waits at most the base value.
        assertEquals(10L, RetryPolicy.backoffCeilingMs(1, BASE, MAX), "attempt 1 ceiling is the base");
        assertEquals(1L, RetryPolicy.backoffCeilingMs(1, 1, MAX), "attempt 1 ceiling is the base for base 1");
    }

    @Test
    void theCeilingDoublesWithEveryAttempt() {
        // Proves: exponential growth: 10, 20, 40, 80, 160 for attempts 1..5.
        long[] expected = {10, 20, 40, 80, 160};
        for (int attempt = 1; attempt <= expected.length; attempt++) {
            assertEquals(expected[attempt - 1], RetryPolicy.backoffCeilingMs(attempt, BASE, MAX), "attempt " + attempt);
        }
    }

    @Test
    void theCeilingIsCappedAtTheMaximum() {
        // Proves: attempt 6 would be 320 ms but the cap is 200 ms; later attempts stay at the cap.
        assertEquals(MAX, RetryPolicy.backoffCeilingMs(6, BASE, MAX), "attempt 6 is capped");
        assertEquals(MAX, RetryPolicy.backoffCeilingMs(7, BASE, MAX), "attempt 7 is capped");
        assertEquals(MAX, RetryPolicy.backoffCeilingMs(20, BASE, MAX), "attempt 20 is capped");
    }

    @Test
    void aHugeAttemptNumberDoesNotOverflow() {
        // Proves: 2^(attempt-1) overflows long for attempt >= 64: the result must still be the cap, never negative or zero.
        for (int attempt : new int[] {31, 32, 33, 62, 63, 64, 65, 100, 1_000, Integer.MAX_VALUE}) {
            long ceiling = RetryPolicy.backoffCeilingMs(attempt, BASE, MAX);
            assertEquals(MAX, ceiling, "attempt " + attempt + " must be the cap, not an overflowed value");
        }
    }

    @Test
    void aHugeBaseDoesNotOverflowEither() {
        // Proves: base * 2^n overflowing long still yields the cap.
        assertEquals(1_000L, RetryPolicy.backoffCeilingMs(5, Long.MAX_VALUE / 2, 1_000), "huge base, small attempt");
        assertEquals(1_000L, RetryPolicy.backoffCeilingMs(60, Long.MAX_VALUE / 2, 1_000), "huge base, large attempt");
    }

    @Test
    void aBaseAboveTheMaximumIsCappedAtTheMaximum() {
        // Proves: the cap also applies to the very first attempt.
        assertEquals(200L, RetryPolicy.backoffCeilingMs(1, 500, 200), "base 500 is capped to 200");
    }

    @Test
    void theCeilingIsNeverNegativeAndNeverDecreasesAcrossAttempts() {
        // Proves: monotonic and bounded for attempts 1..200: 0 <= ceiling <= max, non-decreasing.
        long previous = 0;
        for (int attempt = 1; attempt <= 200; attempt++) {
            long ceiling = RetryPolicy.backoffCeilingMs(attempt, BASE, MAX);
            assertTrue(ceiling >= 0, "attempt " + attempt + " ceiling is not negative: " + ceiling);
            assertTrue(ceiling <= MAX, "attempt " + attempt + " ceiling is within the cap: " + ceiling);
            assertTrue(ceiling >= previous, "attempt " + attempt + " ceiling does not decrease: " + ceiling + " < " + previous);
            previous = ceiling;
        }
    }

    @Test
    void jitterStaysBetweenZeroAndTheCeiling() {
        // Proves: full jitter: every sample is within [0, ceiling] (inclusive).
        for (long ceiling : new long[] {1, 10, 50, 200}) {
            for (int i = 0; i < 5_000; i++) {
                long jitter = RetryPolicy.jitterMs(ceiling);
                assertTrue(jitter >= 0 && jitter <= ceiling, "jitter " + jitter + " must be within [0, " + ceiling + "]");
            }
        }
    }

    @Test
    void jitterOfAZeroCeilingIsZero() {
        // Proves: no wait is possible when the ceiling is zero.
        for (int i = 0; i < 100; i++) {
            assertEquals(0L, RetryPolicy.jitterMs(0), "jitter of ceiling 0");
        }
    }

    @Test
    void jitterCoversBothHalvesOfTheRange() {
        // Proves: the jitter is really random over the range (not a constant): low and high samples both occur.
        long min = Long.MAX_VALUE;
        long max = Long.MIN_VALUE;
        for (int i = 0; i < 5_000; i++) {
            long jitter = RetryPolicy.jitterMs(100);
            min = Math.min(min, jitter);
            max = Math.max(max, jitter);
        }
        assertTrue(min < 30, "some sample is in the lower part of [0, 100]: min " + min);
        assertTrue(max > 70, "some sample is in the upper part of [0, 100]: max " + max);
    }
}
