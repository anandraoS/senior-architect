package com.senior.payplay.core.view;

/**
 * Read model of a payment as the API shows it (strings for enums and timestamps, so the web layer
 * serializes the record as it is). Pattern: Data Transfer Object; the domain aggregate never leaves
 * the core.
 */
public record PaymentView(String paymentId, String orderId, long amount, String currency, String method,
                          String instrumentMask, String provider, long fee, String status, long refundedAmount,
                          String failureCode, String createdAt, String updatedAt) {
}
