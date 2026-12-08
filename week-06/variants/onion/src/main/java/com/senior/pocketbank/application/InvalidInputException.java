package com.senior.pocketbank.application;

/** Application ring: the caller's input is malformed (answered 400 by the web adapter). */
public final class InvalidInputException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    private InvalidInputException(String code, String message) {
        super(code, message);
    }

    /** The Idempotency-Key header is missing. */
    public static InvalidInputException idempotencyKeyRequired() {
        return new InvalidInputException("idempotency_key_required", "the Idempotency-Key header is required");
    }

    /** The Idempotency-Key does not match {@code ^[A-Za-z0-9._-]{8,64}$}. */
    public static InvalidInputException invalidIdempotencyKey() {
        return new InvalidInputException("invalid_idempotency_key",
                "the Idempotency-Key must be 8 to 64 characters of letters, digits, dot, underscore or hyphen");
    }

    /** An account id does not match {@code ^[A-Za-z0-9-]{1,32}$}. */
    public static InvalidInputException invalidAccountId() {
        return new InvalidInputException("invalid_account_id",
                "the account id must be 1 to 32 characters of letters, digits or hyphen");
    }

    /** The request is malformed in any other way (body shape, lab parameter). */
    public static InvalidInputException invalidRequest() {
        return new InvalidInputException("invalid_request", "the request is invalid");
    }
}
