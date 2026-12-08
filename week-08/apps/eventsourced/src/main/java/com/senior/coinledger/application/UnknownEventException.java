package com.senior.coinledger.application;

/**
 * Application exception: a stored event cannot be understood (unknown type, schema version above the current one, or a
 * payload that does not match its schema). This is a data or deployment problem, not a client mistake: the web layer
 * answers 500 {@code internal_error}.
 */
public final class UnknownEventException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a neutral description (never the payload text)
     */
    public UnknownEventException(String message) {
        super(message);
    }
}
