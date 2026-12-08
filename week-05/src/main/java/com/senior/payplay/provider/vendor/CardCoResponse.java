package com.senior.payplay.provider.vendor;

/**
 * CardCo's own response: an ISO-8583-style two character code. {@code 00} approved, {@code 51} declined (insufficient
 * funds), {@code 25} unable to locate the transaction, {@code 14} invalid card, {@code 91} issuer timeout.
 * {@code authId} is the vendor's authorisation id (empty unless approved); {@code reason} is a short vendor text.
 */
public record CardCoResponse(String code, String authId, String reason) {

    public static final String APPROVED = "00";
    public static final String DECLINED = "51";
    public static final String UNKNOWN_TRANSACTION = "25";
    public static final String INVALID_CARD = "14";
    public static final String ISSUER_TIMEOUT = "91";
}
