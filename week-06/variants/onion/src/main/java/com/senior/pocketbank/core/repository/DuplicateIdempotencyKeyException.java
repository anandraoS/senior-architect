package com.senior.pocketbank.core.repository;

/**
 * Domain-services ring: raised by {@link TransferRepository#save} when the idempotency key is already stored. It is part of
 * the repository contract (not a JDBC exception): the JDBC adapter translates its unique-key violation into this type, the
 * memory adapter raises it on a duplicate, and the application service answers the loser of a race as a replay.
 */
public final class DuplicateIdempotencyKeyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception (the key is deliberately not part of the message). */
    public DuplicateIdempotencyKeyException() {
        super("an idempotency key is already stored");
    }
}
