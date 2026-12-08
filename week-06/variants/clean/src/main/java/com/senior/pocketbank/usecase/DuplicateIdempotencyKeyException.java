package com.senior.pocketbank.usecase;

/**
 * Use-case ring, part of the {@link TransferGateway} contract: a transfer with this idempotency key was stored by a
 * concurrent request between our lookup and our insert. The gateway translates its own technology error (a unique-key
 * violation) into this type, so the interactor can answer the request as a replay without ever seeing SQL.
 */
public final class DuplicateIdempotencyKeyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param cause the technology error, kept for diagnostics only
     */
    public DuplicateIdempotencyKeyException(Throwable cause) {
        super("idempotency key already stored", cause);
    }
}
