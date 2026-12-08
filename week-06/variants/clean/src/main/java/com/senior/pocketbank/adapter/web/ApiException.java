package com.senior.pocketbank.adapter.web;

/**
 * Interface adapter (web): an HTTP-level failure detected by the web adapter itself (media type, JSON shape, missing header,
 * a bad lab parameter). Business failures are NOT this type: they are domain exceptions classified by the use-case ring.
 */
public final class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ApiError error;

    /**
     * Creates the exception.
     *
     * @param error the error body to send
     */
    public ApiException(ApiError error) {
        super(error.message());
        this.error = error;
    }

    /**
     * The error body to send.
     *
     * @return the error
     */
    public ApiError error() {
        return error;
    }
}
