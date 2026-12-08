package com.senior.coinledger.web;

/**
 * Web layer: a failure the web layer itself detects (a malformed request, an unknown lab id, a refused lab parameter). It
 * carries the HTTP status and the contract error code; {@link ApiExceptionHandler} turns it into the contract error body
 * {@code {"status":..,"error":"..","message":".."}}. Failures of the business code (domain and application exceptions) are
 * NOT converted into this class: the handler maps them by type, so the application layer stays free of HTTP.
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    /**
     * Creates a failure with the standard message of its code.
     *
     * @param status the HTTP status
     * @param code   the contract error code
     */
    public ApiException(int status, String code) {
        this(status, code, ApiJson.standardMessage(code));
    }

    /**
     * Creates a failure with an explicit message.
     *
     * @param status  the HTTP status
     * @param code    the contract error code
     * @param message the message of the error body (never a secret, never a stack trace)
     */
    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /**
     * Returns the HTTP status.
     *
     * @return the status
     */
    public int status() {
        return status;
    }

    /**
     * Returns the contract error code.
     *
     * @return the code
     */
    public String code() {
        return code;
    }
}
