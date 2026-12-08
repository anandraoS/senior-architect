package com.senior.coinledger.application.port;

/**
 * Infrastructure failure of a port (unchecked): the store could not do its job (connection lost, constraint violated
 * where the code promised it could not be, corrupt stream). The web layer answers 500 {@code internal_error}.
 *
 * <p>The message must never contain a password, a connection URL with credentials or a stack; implementations wrap the
 * cause but pass only a neutral text.
 */
public class StoreException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a neutral description
     */
    public StoreException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a cause.
     *
     * @param message a neutral description
     * @param cause   the underlying failure
     */
    public StoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
