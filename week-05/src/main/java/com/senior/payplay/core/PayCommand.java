package com.senior.payplay.core;

/**
 * The web layer's request to create a payment, as raw values: nothing is validated or parsed yet, so
 * the single place of validation is {@link PaymentService} (and the legacy baseline duplicates it on
 * purpose).
 *
 * <p>Pattern: Command object (a parameter object for the facade seam).
 *
 * @param waitMs how long the caller is willing to wait for an asynchronous confirmation (0 to 5000)
 */
public record PayCommand(String idempotencyKey, String orderId, Long amount, String currency, String method,
                         String instrument, String providerHint, long waitMs) {
}
