package com.senior.payplay.provider.vendor;

/** ZenPay's own "connection failed" failure (unchecked, a different type for every vendor on purpose). */
public class ZenPayConnectionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ZenPayConnectionException(String message) {
        super(message);
    }
}
