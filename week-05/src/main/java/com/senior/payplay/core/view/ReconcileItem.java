package com.senior.payplay.core.view;

/** One payment that reconciliation resolved: its status before and after and why. */
public record ReconcileItem(String paymentId, String provider, String before, String after, String reason) {
}
