package com.senior.pocketbank.web;

import tools.jackson.databind.json.JsonMapper;

/**
 * The error body of the contract: exactly {@code {"status":422,"error":"insufficient_funds","message":"..."}}, in this
 * field order (architectural role: response record of the web layer). The codes and the framework message texts are
 * constants here, the one place where a code and its text are defined; the business exceptions carry their own text.
 *
 * @param status  HTTP status, repeated in the body
 * @param error   machine-readable code
 * @param message human-readable text, never an exception class, a stack, an SQL text or a secret
 */
public record ApiError(int status, String error, String message) {

    public static final String INVALID_REQUEST = "invalid_request";
    public static final String IDEMPOTENCY_KEY_REQUIRED = "idempotency_key_required";
    public static final String INVALID_IDEMPOTENCY_KEY = "invalid_idempotency_key";
    public static final String INVALID_ACCOUNT_ID = "invalid_account_id";
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";
    public static final String NOT_FOUND = "not_found";
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    public static final String NOT_ACCEPTABLE = "not_acceptable";
    public static final String REQUEST_ERROR = "request_error";
    public static final String INTERNAL_ERROR = "internal_error";
    public static final String ACCOUNT_NOT_FOUND = "account_not_found";
    public static final String TRANSFER_NOT_FOUND = "transfer_not_found";
    public static final String INSUFFICIENT_FUNDS = "insufficient_funds";
    public static final String IDEMPOTENCY_KEY_REUSED = "idempotency_key_reused";
    public static final String SAME_ACCOUNT = "same_account";
    public static final String INVALID_AMOUNT = "invalid_amount";
    public static final String TRANSFER_FAILED = "transfer_failed";

    public static final String MSG_NOT_FOUND = "no such resource";
    public static final String MSG_METHOD_NOT_ALLOWED = "the method is not allowed for this resource";
    public static final String MSG_NOT_ACCEPTABLE = "the requested representation is not available";
    public static final String MSG_UNSUPPORTED_MEDIA_TYPE = "the body must be application/json in UTF-8";
    public static final String MSG_REQUEST_ERROR = "the request cannot be processed";
    public static final String MSG_INTERNAL_ERROR = "an internal error occurred";

    /**
     * The body text, written by the single web-layer mapper (field order = record component order).
     *
     * @param mapper the strict mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(this);
    }
}
