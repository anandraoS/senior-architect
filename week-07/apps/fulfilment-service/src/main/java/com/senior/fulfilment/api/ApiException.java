package com.senior.fulfilment.api;

/**
 * API layer: an HTTP-level failure found while handling a request, carrying the contract error to answer. Thrown by the
 * controllers and the body reader, translated by {@link ApiExceptionHandler}. It has no stack trace on purpose: it is an
 * expected outcome, not a defect.
 */
public final class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ApiError error;

    /**
     * Creates the exception.
     *
     * @param error the error to answer
     */
    public ApiException(ApiError error) {
        super(error.message(), null, false, false);
        this.error = error;
    }

    /**
     * The error to answer.
     *
     * @return never null
     */
    public ApiError error() {
        return error;
    }
}
