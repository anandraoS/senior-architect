package com.senior.pocketbank.model;

/**
 * A transfer failed unexpectedly after a full rollback; maps to 500 {@code transfer_failed}. The internal cause (if any)
 * is logged by the web layer and never shown to a client.
 */
public class TransferFailedException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** The only client-visible text of every transfer failure (one place for the message). */
    public static final String MESSAGE = "the transfer could not be completed; nothing was changed";

    /** Creates the exception without a cause. */
    public TransferFailedException() {
        super(MESSAGE);
    }

    /**
     * Creates the exception around an unexpected internal failure.
     *
     * @param cause the internal cause
     */
    public TransferFailedException(Throwable cause) {
        super(MESSAGE, cause);
    }
}
