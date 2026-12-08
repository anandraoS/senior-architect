package com.senior.coinledger.crud;

/**
 * Role: the one business or request failure of the CRUD baseline. It carries the HTTP status and the contract error code
 * (the body is {@code {"status":..,"error":"..","message":".."}}), so {@code web.ApiExceptionHandler} needs no table.
 * Spring-free on purpose: the service, the strict JSON reader and the lab guard all raise it and plain tests can catch it.
 *
 * <p>The message texts of the service-level codes live here (one place); the generic codes (not_found, 405, 415, 500, the lab
 * guard) get their text from {@code web.ApiJson#standardMessage}. A message never contains a value taken from the request.
 */
public final class LedgerException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    /**
     * Creates a failure.
     *
     * @param status  the HTTP status
     * @param code    the contract error code
     * @param message the human readable message (free text, never a request value)
     */
    public LedgerException(int status, String code, String message) {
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

    /**
     * 400 {@code invalid_request}: a request shape problem.
     *
     * @param detail what is wrong, without echoing a value
     * @return the exception
     */
    public static LedgerException invalidRequest(String detail) {
        return new LedgerException(400, "invalid_request", detail);
    }

    /**
     * 415 {@code unsupported_media_type}: the body is not JSON in UTF-8.
     *
     * @return the exception
     */
    public static LedgerException unsupportedMediaType() {
        return new LedgerException(415, "unsupported_media_type", "the request body must be application/json in UTF-8");
    }

    /**
     * 422 {@code invalid_points}: points outside 1..1000000.
     *
     * @return the exception
     */
    public static LedgerException invalidPoints() {
        return new LedgerException(422, "invalid_points", "points must be between 1 and 1000000");
    }

    /**
     * 422 {@code insufficient_points}: a redeem larger than the balance.
     *
     * @return the exception
     */
    public static LedgerException insufficientPoints() {
        return new LedgerException(422, "insufficient_points", "the balance is lower than the points to redeem");
    }

    /**
     * 404 {@code member_not_found}: the member has no transactions.
     *
     * @return the exception
     */
    public static LedgerException memberNotFound() {
        return new LedgerException(404, "member_not_found", "no such member");
    }

    /**
     * 404 {@code version_not_found}: the member has no transaction with that version.
     *
     * @return the exception
     */
    public static LedgerException versionNotFound() {
        return new LedgerException(404, "version_not_found", "no such version");
    }

    /**
     * 501 {@code not_supported}: the baseline cannot answer a past balance (BASELINE FLAW: no time travel).
     *
     * @return the exception
     */
    public static LedgerException notSupported() {
        return new LedgerException(501, "not_supported", "the CRUD ledger keeps no past balances");
    }
}
