package com.senior.payplay.core;

/**
 * The web layer's request to refund (part of) a payment, as raw values.
 *
 * <p>Pattern: Command object.
 */
public record RefundCommand(String idempotencyKey, String paymentId, Long amount, String reason) {
}
