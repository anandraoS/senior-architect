package com.senior.pocketbank.web;

/**
 * A failure decided by the web layer itself (media type, body shape, header and path format, lab input), carrying the
 * {@link ApiError} to answer with (architectural role: exception type of the web layer). Business failures are model
 * exceptions instead; {@link ApiExceptionHandler} maps both kinds to the same body.
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ApiError error;

    /**
     * Creates the exception.
     *
     * @param error the error body to answer with
     */
    public ApiException(ApiError error) {
        super(error.message());
        this.error = error;
    }

    /** The error body to answer with. */
    public ApiError error() {
        return error;
    }

    /** 400 {@code invalid_request}. */
    public static ApiException invalidRequest(String message) {
        return new ApiException(new ApiError(400, ApiError.INVALID_REQUEST, message));
    }

    /** 400 {@code idempotency_key_required}. */
    public static ApiException idempotencyKeyRequired() {
        return new ApiException(new ApiError(400, ApiError.IDEMPOTENCY_KEY_REQUIRED,
                "the Idempotency-Key header is required"));
    }

    /** 400 {@code invalid_idempotency_key}. */
    public static ApiException invalidIdempotencyKey() {
        return new ApiException(new ApiError(400, ApiError.INVALID_IDEMPOTENCY_KEY,
                "the Idempotency-Key must be 8 to 64 characters of letters, digits, dot, underscore or hyphen"));
    }

    /** 400 {@code invalid_account_id}. */
    public static ApiException invalidAccountId() {
        return new ApiException(new ApiError(400, ApiError.INVALID_ACCOUNT_ID,
                "an account id is 1 to 32 characters of letters, digits or hyphen"));
    }

    /** 415 {@code unsupported_media_type}. */
    public static ApiException unsupportedMediaType() {
        return new ApiException(new ApiError(415, ApiError.UNSUPPORTED_MEDIA_TYPE, ApiError.MSG_UNSUPPORTED_MEDIA_TYPE));
    }

    /** 404 {@code not_found}. */
    public static ApiException notFound() {
        return new ApiException(new ApiError(404, ApiError.NOT_FOUND, ApiError.MSG_NOT_FOUND));
    }
}
