package com.senior.pocketbank.application.port.out;

/**
 * Failure declared by {@link TransferStorePort#saveTransfer}: a concurrent request with the same idempotency key committed
 * first (a unique-key violation in a database adapter). The core never catches it: the transaction must end first, so the
 * decorator in the composition root catches it AFTER the failed transaction and runs the use case once more, which then
 * finds the stored transfer and answers a replay (or a key reuse).
 */
public final class IdempotencyRaceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the failure.
     *
     * @param cause the technical cause (kept for the server log, never shown to a client)
     */
    public IdempotencyRaceException(Throwable cause) {
        super("the idempotency key was stored by a concurrent request", cause);
    }
}
