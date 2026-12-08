package com.senior.payplay.provider.vendor;

/**
 * ZenPay's own result object: a status word ({@code PAID}, {@code REJECTED}, {@code REFUNDED}, {@code TIMEOUT},
 * {@code NOT_FOUND}), a receipt id (empty unless money moved) and a reason text.
 */
public record ZenPayResult(String status, String receiptId, String reason) {

    public static final String PAID = "PAID";
    public static final String REJECTED = "REJECTED";
    public static final String REFUNDED = "REFUNDED";
    public static final String TIMEOUT = "TIMEOUT";
    public static final String NOT_FOUND = "NOT_FOUND";
}
