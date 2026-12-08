package com.senior.pocketbank.adapter.web;

import com.senior.pocketbank.usecase.FailureKind;

/**
 * Interface adapter (web): the ONE place that knows which status, code and message text belongs to which failure. The
 * use-case ring speaks in {@link FailureKind}; here it becomes HTTP. Every code and every message appears exactly once.
 */
public final class ApiErrors {

    /** Code of a malformed or ill-typed request body or parameter. */
    public static final String INVALID_REQUEST = "invalid_request";
    /** Code of a missing {@code Idempotency-Key} header. */
    public static final String IDEMPOTENCY_KEY_REQUIRED = "idempotency_key_required";
    /** Code of a media type other than JSON in UTF-8. */
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";
    /** Code of an unknown path. */
    public static final String NOT_FOUND = "not_found";
    /** Code of a known path with the wrong method. */
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    /** Code of an unexpected failure outside a transfer. */
    public static final String INTERNAL_ERROR = "internal_error";
    /** Code of any other framework-level client error. */
    public static final String REQUEST_ERROR = "request_error";

    private ApiErrors() {
    }

    /**
     * Translates a use-case failure into the HTTP error.
     *
     * @param kind the classified failure
     * @return status, code and message
     */
    public static ApiError forKind(FailureKind kind) {
        return switch (kind) {
            case INVALID_IDEMPOTENCY_KEY -> new ApiError(400, "invalid_idempotency_key",
                    "the Idempotency-Key must be 8 to 64 characters of letters, digits, dot, dash or underscore");
            case INVALID_AMOUNT -> new ApiError(422, "invalid_amount", "amountMinor must be between 1 and 100000000");
            case SAME_ACCOUNT -> new ApiError(422, "same_account", "fromAccount and toAccount must be different accounts");
            case ACCOUNT_NOT_FOUND -> new ApiError(404, "account_not_found", "the account does not exist");
            case INSUFFICIENT_FUNDS -> new ApiError(422, "insufficient_funds", "the balance is below the amount");
            case IDEMPOTENCY_KEY_REUSED -> new ApiError(422, "idempotency_key_reused",
                    "the Idempotency-Key was already used for a different request");
            case INVALID_ACCOUNT_ID -> new ApiError(400, "invalid_account_id",
                    "the account id must be 1 to 32 characters of letters, digits or dash");
            case TRANSFER_NOT_FOUND -> new ApiError(404, "transfer_not_found", "the transfer does not exist");
            case TRANSFER_FAILED -> new ApiError(500, "transfer_failed",
                    "the transfer could not be completed; nothing was changed");
        };
    }

    /** The request body is not what the contract accepts. */
    static ApiException invalidRequest() {
        return new ApiException(new ApiError(400, INVALID_REQUEST, "the request is invalid"));
    }

    /** The {@code Idempotency-Key} header is missing. */
    static ApiException idempotencyKeyRequired() {
        return new ApiException(new ApiError(400, IDEMPOTENCY_KEY_REQUIRED, "the Idempotency-Key header is required"));
    }

    /** The media type is not {@code application/json} in UTF-8. */
    static ApiException unsupportedMediaType() {
        return new ApiException(new ApiError(415, UNSUPPORTED_MEDIA_TYPE, "the request must be application/json in UTF-8"));
    }

    /** Public variant of {@link #invalidRequest()} for the framework layer's lab endpoint. */
    public static ApiException invalidRequestParameter() {
        return invalidRequest();
    }

    /** Message of the 404 for an unknown path. */
    static ApiError notFound() {
        return new ApiError(404, NOT_FOUND, "no such resource");
    }

    /** Message of the 405 for a known path with an unsupported method. */
    static ApiError methodNotAllowed() {
        return new ApiError(405, METHOD_NOT_ALLOWED, "the method is not allowed for this resource");
    }

    /** The last-resort 500 outside a transfer; never reveals a cause. */
    static ApiError internalError() {
        return new ApiError(500, INTERNAL_ERROR, "an unexpected error occurred");
    }

    /** Any other client error produced by the framework (for example 406 or 413). */
    static ApiError requestError(int status) {
        return new ApiError(status, REQUEST_ERROR, "the request could not be processed");
    }
}
