package com.senior.payplay.provider.fee;

/**
 * Strategy: a percentage of the amount expressed in basis points (200 = 2.00 percent), integer arithmetic, rounded
 * down. {@code amount * basisPoints} cannot overflow for the gateway's amounts (at most 10,000,000).
 */
public record PercentFee(int basisPoints) implements FeePolicy {

    public PercentFee {
        if (basisPoints < 0 || basisPoints > 10_000) {
            throw new IllegalArgumentException("basis points must be between 0 and 10000");
        }
    }

    @Override
    public long feeFor(long amount) {
        return Math.multiplyExact(amount, (long) basisPoints) / 10_000L;
    }

    @Override
    public String description() {
        // Locale.ROOT: ASCII digits whatever the machine's default locale is (the text is shown by the API and asserted)
        return (basisPoints / 100) + "." + String.format(java.util.Locale.ROOT, "%02d", basisPoints % 100)
                + " percent of the amount";
    }
}
