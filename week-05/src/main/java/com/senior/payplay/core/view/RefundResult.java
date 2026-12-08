package com.senior.payplay.core.view;

/** Answer of a refund request: the refund and whether it is the replay of an earlier request. */
public record RefundResult(RefundView refund, boolean replayed) {
}
