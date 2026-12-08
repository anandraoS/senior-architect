package com.senior.payplay.port;

/**
 * The gateway's request to refund part or all of a charge. {@code merchantRef} is the payment id that was charged,
 * {@code refundRef} the refund id (vendors dedupe refunds by it), {@code amount} minor units.
 */
public record ProviderRefund(String merchantRef, String refundRef, long amount) {
}
