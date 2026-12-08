package com.senior.payplay.provider.vendor;

/** ZenPay's own payment order shape (amounts in paise, the payer is a token). */
public record ZenPayOrder(String orderNumber, long amountInPaise, String payerToken) {

    @Override
    public String toString() {
        return "ZenPayOrder[orderNumber=" + orderNumber + ", amountInPaise=" + amountInPaise + ", payerToken=***]";
    }
}
