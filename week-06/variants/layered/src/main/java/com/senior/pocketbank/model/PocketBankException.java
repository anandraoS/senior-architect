package com.senior.pocketbank.model;

/**
 * Base of the business exceptions (architectural role: passive exception type of the model package; it knows nothing
 * about HTTP, the web layer's ApiExceptionHandler decides statuses and codes). All are unchecked, so a
 * {@code @Transactional} service method rolls back when one of them leaves it.
 */
public abstract class PocketBankException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message the client-safe text (never an exception class, a stack, an SQL text or a secret)
     */
    protected PocketBankException(String message) {
        super(message);
    }

    /**
     * Creates the exception with an internal cause that is logged but never shown to a client.
     *
     * @param message the client-safe text
     * @param cause   the internal cause
     */
    protected PocketBankException(String message, Throwable cause) {
        super(message, cause);
    }
}
