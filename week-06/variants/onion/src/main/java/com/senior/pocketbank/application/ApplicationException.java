package com.senior.pocketbank.application;

/**
 * Application ring: base of every failure the application services report to their callers. It carries the stable error
 * {@code code} of the HTTP contract and a client-safe message; it does NOT carry an HTTP status (that is the web adapter's
 * decision, made by one mapping over the four subclasses). The hierarchy is sealed so the mapping is exhaustive.
 */
public abstract sealed class ApplicationException extends RuntimeException
        permits InvalidInputException, NotFoundException, RuleViolationException, TransferFailedException {

    private static final long serialVersionUID = 1L;

    private final String code;

    /**
     * Creates the exception.
     *
     * @param code    stable machine-readable error code
     * @param message client-safe text
     */
    protected ApplicationException(String code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * Creates the exception with a cause (kept for the server log, never shown to clients).
     *
     * @param code    stable machine-readable error code
     * @param message client-safe text
     * @param cause   the underlying failure
     */
    protected ApplicationException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    /**
     * The error code of the contract.
     *
     * @return for example {@code insufficient_funds}
     */
    public String code() {
        return code;
    }
}
