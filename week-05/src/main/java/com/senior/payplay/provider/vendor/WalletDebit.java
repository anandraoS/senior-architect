package com.senior.payplay.provider.vendor;

/** Walletly's own debit request shape. */
public record WalletDebit(String merchantRef, long amountMinor, String walletId) {

    @Override
    public String toString() {
        return "WalletDebit[merchantRef=" + merchantRef + ", amountMinor=" + amountMinor + ", walletId=***]";
    }
}
