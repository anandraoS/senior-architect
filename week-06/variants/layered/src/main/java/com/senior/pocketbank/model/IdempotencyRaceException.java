package com.senior.pocketbank.model;

/**
 * Raised by the repository when the unique constraint on {@code transfers.idempotency_key} rejects an insert: another
 * request with the same key committed first. The failed transaction is aborted, so the answer (a replay or a reuse
 * error) must be produced AFTER it, by a new transaction started from outside the {@code @Transactional} proxy: the
 * web layer's TransferController does that. It is never shown to a client.
 */
public class IdempotencyRaceException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param cause the translated unique violation
     */
    public IdempotencyRaceException(Throwable cause) {
        super("a concurrent request used the same Idempotency-Key", cause);
    }
}
