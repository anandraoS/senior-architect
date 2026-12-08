package com.senior.payplay.provider.vendor;

/** ZenPay's own refund order shape; {@code refundNumber} makes the refund idempotent at the vendor. */
public record ZenPayRefundOrder(String orderNumber, String refundNumber, long amountInPaise) {
}
