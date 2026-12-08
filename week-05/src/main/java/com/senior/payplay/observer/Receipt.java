package com.senior.payplay.observer;

import java.time.Instant;

/**
 * Proof of a successful payment, issued once by the {@link ReceiptListener}. The receipt number is
 * {@code RCT-} plus the payment number (PAY-000001 gives RCT-000001).
 */
public record Receipt(String receiptNumber, String paymentId, String orderId, long amount, String currency,
                      String provider, Instant issuedAt) {
}
