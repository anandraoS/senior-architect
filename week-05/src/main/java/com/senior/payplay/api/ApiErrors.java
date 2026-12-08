package com.senior.payplay.api;

import com.senior.payplay.core.Errors;
import com.senior.payplay.domain.PayPlayException;

/**
 * The errors of the web layer, each code with its message text in exactly one place (brief 3.7). Codes that the core also
 * produces ({@code invalid_idempotency_key}, {@code invalid_request}, {@code invalid_wait}, {@code invalid_payment_id},
 * {@code invalid_order_id}, {@code unknown_order}, {@code unknown_provider}, {@code internal_error}) take their text from
 * {@link Errors}; the codes that only the filters, the strict reader and the framework mapping can produce are defined here.
 * Filters, controllers and the exception handler all go through this class.
 */
public final class ApiErrors {

    public static final String INVALID_REQUEST = "invalid_request";
    public static final String MALFORMED_JSON = "malformed_json";
    public static final String PAYLOAD_TOO_LARGE = "payload_too_large";
    public static final String LENGTH_REQUIRED = "length_required";
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";
    public static final String UNAUTHORIZED = "unauthorized";
    public static final String ADMIN_DISABLED = "admin_disabled";
    public static final String NOT_FOUND = "not_found";
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    public static final String NOT_ACCEPTABLE = "not_acceptable";
    public static final String REQUEST_ERROR = "request_error";
    public static final String INTERNAL_ERROR = "internal_error";

    public static final String MSG_MALFORMED_JSON = "the request body is not valid JSON";
    public static final String MSG_PAYLOAD_TOO_LARGE = "the request body must not exceed " + Limits.MAX_BODY_BYTES + " bytes";
    public static final String MSG_LENGTH_REQUIRED = "a Content-Length header is required";
    public static final String MSG_UNSUPPORTED_MEDIA_TYPE = "Content-Type must be application/json";
    public static final String MSG_UNAUTHORIZED = "a valid X-Admin-Token header is required";
    public static final String MSG_ADMIN_DISABLED = "the admin endpoint is not enabled on this server";
    public static final String MSG_NOT_FOUND = "not found";
    public static final String MSG_METHOD_NOT_ALLOWED = "the method is not allowed for this resource";
    public static final String MSG_NOT_ACCEPTABLE = "the requested representation is not available";
    public static final String MSG_REQUEST_ERROR = "the request could not be processed";

    private ApiErrors() {
    }

    public static PayPlayException invalidIdempotencyKey() {
        return Errors.invalidIdempotencyKey();
    }

    /** A wrong shape, unknown property, missing property or wrong type; the message says which, never the value. */
    public static PayPlayException invalidRequest(String message) {
        return Errors.invalidRequest(message);
    }

    public static PayPlayException malformedJson() {
        return new PayPlayException(400, MALFORMED_JSON, MSG_MALFORMED_JSON);
    }

    public static PayPlayException invalidWait() {
        return Errors.invalidWait();
    }

    public static PayPlayException invalidPaymentId() {
        return Errors.invalidPaymentId();
    }

    public static PayPlayException invalidOrderId() {
        return Errors.invalidOrderId();
    }

    public static PayPlayException payloadTooLarge() {
        return new PayPlayException(413, PAYLOAD_TOO_LARGE, MSG_PAYLOAD_TOO_LARGE);
    }

    public static PayPlayException unsupportedMediaType() {
        return new PayPlayException(415, UNSUPPORTED_MEDIA_TYPE, MSG_UNSUPPORTED_MEDIA_TYPE);
    }

    public static PayPlayException unauthorized() {
        return new PayPlayException(401, UNAUTHORIZED, MSG_UNAUTHORIZED);
    }

    public static PayPlayException adminDisabled() {
        return new PayPlayException(503, ADMIN_DISABLED, MSG_ADMIN_DISABLED);
    }

    public static PayPlayException unknownOrder() {
        return Errors.unknownOrder();
    }

    public static PayPlayException notFound() {
        return new PayPlayException(404, NOT_FOUND, MSG_NOT_FOUND);
    }

    /** The generic 500 (same text as the core's internal error). */
    public static PayPlayException internalError() {
        return Errors.internalError();
    }
}
