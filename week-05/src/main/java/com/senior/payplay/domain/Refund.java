package com.senior.payplay.domain;

import java.time.Instant;

/**
 * A recorded refund (money already returned at the provider). Immutable value.
 */
public record Refund(String refundId, String idempotencyKey, long amount, String reason, Instant at) {
}
