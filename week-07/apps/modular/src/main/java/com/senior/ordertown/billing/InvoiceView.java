package com.senior.ordertown.billing;

/**
 * Module API of {@code billing}: the read-only view of one simulated invoice. All money is in minor units (never
 * {@code double}); {@code issuedAt} is a UTC ISO-8601 string with seconds, for example {@code 2026-01-15T10:00:00Z}.
 *
 * <p>Component order is the JSON field order of the contract: invoiceId, orderId, subtotalMinor, taxMinor, totalMinor,
 * currency, issuedAt.
 *
 * @param invoiceId     {@code INV-} plus six digits
 * @param orderId       the order this invoice belongs to (an order has at most one invoice)
 * @param subtotalMinor sum of the order line totals
 * @param taxMinor      18 percent of the subtotal, rounded half up with integer arithmetic
 * @param totalMinor    subtotal plus tax
 * @param currency      always {@code INR}
 * @param issuedAt      the instant of issue, truncated to seconds
 */
public record InvoiceView(
        String invoiceId,
        String orderId,
        long subtotalMinor,
        long taxMinor,
        long totalMinor,
        String currency,
        String issuedAt) {
}
