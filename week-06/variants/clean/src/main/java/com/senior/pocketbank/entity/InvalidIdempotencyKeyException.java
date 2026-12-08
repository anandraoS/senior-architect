package com.senior.pocketbank.entity;

/** Entity ring: the idempotency key does not match the allowed format (8 to 64 characters of letters, digits, dot, dash, underscore). */
public final class InvalidIdempotencyKeyException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InvalidIdempotencyKeyException() {
        super("idempotency key has an invalid format");
    }
}
