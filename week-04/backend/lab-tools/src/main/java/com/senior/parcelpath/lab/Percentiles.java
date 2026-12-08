package com.senior.parcelpath.lab;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.Locale;

/**
 * Nearest-rank percentiles of latency samples. GENERATED / NOT EXECUTED.
 *
 * <p>Input is a {@code long[]} of nanoseconds (not modified, not required to be sorted); results are milliseconds. The
 * nearest-rank method returns an actual sample: for {@code n} samples the p-th percentile is the sample at 1-based rank
 * {@code ceil(p * n / 100)}. An empty input yields {@code 0.000}. Text output always uses three decimals and a dot,
 * independent of the default locale.
 */
public final class Percentiles {

    private Percentiles() {
    }

    /** The p-th percentile (0 &lt; p &lt;= 100) in milliseconds; 0 for empty input. */
    public static double percentileMs(long[] nanos, double percent) {
        if (nanos == null || nanos.length == 0) {
            return 0.0;
        }
        long[] sorted = nanos.clone();
        Arrays.sort(sorted);
        // (p * n) / 100.0: for whole-number percentiles both operations are exact in double arithmetic, so a rank such
        // as 95 of 100 is never pushed to 96 by rounding noise.
        int rank = (int) Math.ceil((percent * sorted.length) / 100.0);
        rank = Math.max(1, Math.min(sorted.length, rank));
        return sorted[rank - 1] / 1_000_000.0;
    }

    /** The largest sample in milliseconds; 0 for empty input. */
    public static double maxMs(long[] nanos) {
        if (nanos == null || nanos.length == 0) {
            return 0.0;
        }
        long max = Long.MIN_VALUE;
        for (long value : nanos) {
            max = Math.max(max, value);
        }
        return max / 1_000_000.0;
    }

    /** Formats milliseconds with exactly three decimals, for example {@code 1.500}. */
    public static String format(double ms) {
        return String.format(Locale.ROOT, "%.3f", ms);
    }

    /** Nearest-rank p50 as text. */
    public static String p50(long[] nanos) {
        return format(percentileMs(nanos, 50));
    }

    /** Nearest-rank p95 as text. */
    public static String p95(long[] nanos) {
        return format(percentileMs(nanos, 95));
    }

    /** Nearest-rank p99 as text. */
    public static String p99(long[] nanos) {
        return format(percentileMs(nanos, 99));
    }

    /** Requests per second with one decimal; 0.0 when no time elapsed. */
    public static String throughputPerSecond(long requests, long elapsedNanos) {
        if (elapsedNanos <= 0) {
            return "0.0";
        }
        return String.format(Locale.ROOT, "%.1f", requests * 1_000_000_000.0 / elapsedNanos);
    }

    /** Prints the three lines {@code p50_ms}, {@code p95_ms}, {@code p99_ms}. */
    public static void print(PrintStream out, long[] nanos) {
        out.println("p50_ms=" + p50(nanos));
        out.println("p95_ms=" + p95(nanos));
        out.println("p99_ms=" + p99(nanos));
    }
}
