package com.senior.payplay.provider.fee;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeePolicyTest {

    @Test
    void twoPercentOfOrderO1IsNineteenNinetyEight() {
        assertEquals(1998, new PercentFee(200).feeFor(99900));
    }

    @Test
    void onePercentOfOrderO1IsNineNinetyNine() {
        assertEquals(999, new PercentFee(100).feeFor(99900));
    }

    @Test
    void percentFeeRoundsDown() {
        assertEquals(0, new PercentFee(200).feeFor(49));   // 0.98 -> 0
        assertEquals(1, new PercentFee(200).feeFor(50));   // exactly 1
        assertEquals(99, new PercentFee(200).feeFor(4950)); // order O3
        assertEquals(0, new PercentFee(0).feeFor(99900));
    }

    @Test
    void flatFeeIgnoresTheAmount() {
        assertEquals(1000, new FlatFee(1000).feeFor(99900));
        assertEquals(1000, new FlatFee(1000).feeFor(1));
        assertEquals(0, new FlatFee(0).feeFor(99900));
    }

    @Test
    void invalidParametersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FlatFee(-1));
        assertThrows(IllegalArgumentException.class, () -> new PercentFee(-1));
        assertThrows(IllegalArgumentException.class, () -> new PercentFee(10_001));
    }

    @Test
    void descriptionsAreHumanReadable() {
        assertEquals("2.00 percent of the amount", new PercentFee(200).description());
        assertEquals("1.00 percent of the amount", new PercentFee(100).description());
        assertEquals("0.05 percent of the amount", new PercentFee(5).description());
        assertEquals("flat 1000 minor units", new FlatFee(1000).description());
    }
}
