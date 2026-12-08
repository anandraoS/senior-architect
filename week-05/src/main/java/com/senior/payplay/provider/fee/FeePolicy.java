package com.senior.payplay.provider.fee;

/**
 * Strategy: how a provider prices a payment. Integer arithmetic on minor units, rounded down, so a fee is
 * reproducible to the paisa.
 */
public interface FeePolicy {

    /** The fee in minor units for a payment of {@code amount} minor units. */
    long feeFor(long amount);

    /** A short human-readable description, shown by {@code GET /api/v1/providers}. */
    String description();
}
