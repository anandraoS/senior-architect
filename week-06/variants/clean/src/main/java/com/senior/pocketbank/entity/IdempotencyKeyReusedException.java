package com.senior.pocketbank.entity;

/** Entity ring: the idempotency key was already used for a DIFFERENT request (another from, to or amount). */
public final class IdempotencyKeyReusedException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public IdempotencyKeyReusedException() {
        super("idempotency key was already used for a different request");
    }
}
