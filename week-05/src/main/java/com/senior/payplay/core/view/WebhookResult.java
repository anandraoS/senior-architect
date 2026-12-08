package com.senior.payplay.core.view;

/**
 * Answer of a webhook: {@code applied}, {@code duplicate} or {@code ignored} (with a reason). A provider
 * must get 2xx for all three so that it stops retrying.
 */
public record WebhookResult(String result, String paymentId, String paymentStatus, String reason) {
}
