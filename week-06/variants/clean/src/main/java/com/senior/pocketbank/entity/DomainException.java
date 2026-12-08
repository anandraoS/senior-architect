package com.senior.pocketbank.entity;

/**
 * Entity ring: base class of every business-rule violation. The text is a constant diagnostic for logs and tests; the HTTP
 * message a client sees is chosen by the web adapter (one place), never taken from here.
 */
public abstract class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message constant diagnostic text without user data
     */
    protected DomainException(String message) {
        super(message);
    }
}
