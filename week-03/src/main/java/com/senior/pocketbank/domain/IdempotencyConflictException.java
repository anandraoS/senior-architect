package com.senior.pocketbank.domain;

/** The Idempotency-Key is already bound to a different from/to/amount. */
public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException(String message) {
        super(message);
    }
}
