package com.senior.payplay.core.view;

/**
 * Answer of a payment request: the payment, whether this call created it, and whether it is the replay
 * of an earlier request with the same idempotency key. Pattern: Data Transfer Object.
 */
public record PayResult(PaymentView payment, boolean created, boolean replayed) {
}
