package com.senior.pocketbank.application;

/**
 * Application ring: the transfer failed unexpectedly (an injected failure, a database error, a bug) AFTER the unit of work
 * rolled everything back. Answered 500 {@code transfer_failed}; the cause is for the server log only.
 */
public final class TransferFailedException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param cause the underlying failure, never shown to clients
     */
    public TransferFailedException(Throwable cause) {
        super("transfer_failed", "the transfer could not be completed and was rolled back", cause);
    }
}
