package com.senior.payplay.provider.vendor;

/** CardCo's own request shape (an adaptee: deliberately unlike every other vendor's). */
public record CardCoRequest(String reference, long amountMinor, String currency, String cardToken) {

    @Override
    public String toString() {
        return "CardCoRequest[reference=" + reference + ", amountMinor=" + amountMinor + ", currency=" + currency
                + ", cardToken=***]";
    }
}
