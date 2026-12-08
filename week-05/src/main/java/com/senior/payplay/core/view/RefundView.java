package com.senior.payplay.core.view;

/** Read model of one refund and the payment's state after it. Pattern: Data Transfer Object. */
public record RefundView(String refundId, String paymentId, long amount, String reason, String paymentStatus,
                         long refundedAmount, String createdAt) {
}
