package com.senior.pocketbank.model;

/** The idempotency key was already used for a DIFFERENT request; maps to 422 {@code idempotency_key_reused}. */
public class IdempotencyKeyReusedException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public IdempotencyKeyReusedException() {
        super("the Idempotency-Key was already used for a different request");
    }
}
