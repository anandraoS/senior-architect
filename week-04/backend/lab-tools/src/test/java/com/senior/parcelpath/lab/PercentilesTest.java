package com.senior.parcelpath.lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests of the nearest-rank percentile helper. GENERATED / NOT EXECUTED. */
class PercentilesTest {

    private static long[] oneToHundredMillis() {
        long[] nanos = new long[100];
        for (int i = 0; i < nanos.length; i++) {
            nanos[i] = (i + 1) * 1_000_000L;
        }
        return nanos;
    }

    @Test
    void nearestRankOnOneHundredSamples() {
        long[] nanos = oneToHundredMillis();
        assertEquals("50.000", Percentiles.p50(nanos));
        assertEquals("95.000", Percentiles.p95(nanos));
        assertEquals("99.000", Percentiles.p99(nanos));
    }

    @Test
    void nearestRankOnTenSamples() {
        long[] nanos = new long[10];
        for (int i = 0; i < nanos.length; i++) {
            nanos[i] = (i + 1) * 1_000_000L;
        }
        assertEquals("5.000", Percentiles.p50(nanos));   // ceil(0.50 * 10) = rank 5
        assertEquals("10.000", Percentiles.p95(nanos));  // ceil(9.5) = rank 10
        assertEquals("10.000", Percentiles.p99(nanos));
    }

    @Test
    void emptyInputGivesZero() {
        assertEquals("0.000", Percentiles.p50(new long[0]));
        assertEquals("0.000", Percentiles.p95(new long[0]));
        assertEquals("0.000", Percentiles.p99(new long[0]));
        assertEquals(0.0, Percentiles.maxMs(new long[0]));
    }

    @Test
    void singleSampleIsEveryPercentile() {
        long[] nanos = {2_500_000L};
        assertEquals("2.500", Percentiles.p50(nanos));
        assertEquals("2.500", Percentiles.p95(nanos));
        assertEquals("2.500", Percentiles.p99(nanos));
    }

    @Test
    void unsortedInputIsHandledAndNotModified() {
        long[] nanos = {9_000_000L, 1_000_000L, 5_000_000L, 3_000_000L, 7_000_000L};
        long[] copy = nanos.clone();
        assertEquals("5.000", Percentiles.p50(nanos)); // sorted 1,3,5,7,9: rank ceil(2.5) = 3 -> 5 ms
        assertEquals(9.0, Percentiles.maxMs(nanos));
        assertArrayEquals(copy, nanos);
    }

    @Test
    void formatUsesThreeDecimalsAndADot() {
        assertEquals("1.500", Percentiles.format(1.5));
        assertEquals("0.001", Percentiles.format(0.001));
        assertEquals("1234.568", Percentiles.format(1234.5678));
        assertEquals("10.0", Percentiles.throughputPerSecond(10, 1_000_000_000L));
        assertEquals("0.0", Percentiles.throughputPerSecond(10, 0));
    }
}
