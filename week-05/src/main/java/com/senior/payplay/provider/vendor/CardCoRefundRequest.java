package com.senior.payplay.provider.vendor;

/** CardCo's own refund request shape. {@code refundId} makes the refund idempotent at the vendor. */
public record CardCoRefundRequest(String reference, String refundId, long amountMinor) {
}
