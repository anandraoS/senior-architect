package com.senior.payplay.provider.vendor;

/** Walletly's own refund result ({@code errorCode} is {@code unknown_charge} when the vendor never debited). */
public record WalletRefundResult(boolean done, String refundTxnId, String errorCode) {
}
