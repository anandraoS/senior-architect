package com.senior.payplay.provider.fee;

/** Strategy: the same fee for every payment (minor units). */
public record FlatFee(long minor) implements FeePolicy {

    public FlatFee {
        if (minor < 0) {
            throw new IllegalArgumentException("a fee cannot be negative");
        }
    }

    @Override
    public long feeFor(long amount) {
        return minor;
    }

    @Override
    public String description() {
        return "flat " + minor + " minor units";
    }
}
