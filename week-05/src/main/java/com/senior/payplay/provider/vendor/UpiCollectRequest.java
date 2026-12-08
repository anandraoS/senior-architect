package com.senior.payplay.provider.vendor;

/** UpiNet's own "collect request" shape: the shopper is asked to approve a debit of {@code vpa}. */
public record UpiCollectRequest(String merchantRef, long amountMinor, String vpa) {
}
