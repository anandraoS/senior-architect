package com.senior.pocketbank.infrastructure.web;

/**
 * Infrastructure (web adapter): thrown by controllers and the body reader for protocol-level problems that never reach
 * the application ring (for example an unsupported media type). Carries the finished {@link ApiError}.
 */
public final class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ApiError error;

    /**
     * Creates the exception.
     *
     * @param error the error body to answer
     */
    public ApiException(ApiError error) {
        super(error.error());
        this.error = error;
    }

    /**
     * The error to answer.
     *
     * @return the body, status included
     */
    public ApiError error() {
        return error;
    }
}
