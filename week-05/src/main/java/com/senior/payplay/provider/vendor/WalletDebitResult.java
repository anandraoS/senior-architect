package com.senior.payplay.provider.vendor;

/**
 * Walletly's own debit result: a boolean plus an error code ({@code insufficient_balance}, {@code timeout},
 * {@code invalid_wallet}); {@code txnId} is the vendor's transaction id (empty unless {@code ok}).
 */
public record WalletDebitResult(boolean ok, String txnId, String errorCode) {
}
