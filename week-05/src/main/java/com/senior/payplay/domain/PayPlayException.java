package com.senior.payplay.domain;

/**
 * The one business exception of the gateway: an HTTP status, a stable machine-readable code (the
 * {@code error} field of the error body) and a message that is safe to show (never an instrument, a
 * secret, a class name or a stack trace).
 *
 * <p>Principle: protected variations. The web layer translates this single type; domain code never
 * knows about HTTP beyond carrying the status number.
 */
public class PayPlayException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int httpStatus;
    private final String code;

    public PayPlayException(int httpStatus, String code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String code() {
        return code;
    }
}
