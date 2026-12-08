package com.senior.phonerush.service;

/**
 * How stock is reserved. Two implementations share one contract and one database schema so they can be compared under the
 * same workload: {@link AtomicCheckoutStrategy} (correct) and {@link UnsafeCheckoutStrategy} (flawed baseline, lab only).
 */
public interface CheckoutStrategy {

    /**
     * @throws com.senior.phonerush.api.ApiException 404 cart_empty, 409 out_of_stock, 409 already_reserved,
     *                                               422 idempotency_key_reused
     */
    ReserveOutcome reserve(ReserveCommand command);
}
