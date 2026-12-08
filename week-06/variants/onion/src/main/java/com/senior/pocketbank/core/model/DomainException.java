package com.senior.pocketbank.core.model;

/**
 * Domain model (centre ring): base of the business-rule violations raised by the domain service. The domain says WHAT rule
 * failed; the application ring translates it into an application exception, and the outer ring into an HTTP status. The
 * message is for logs and tests, never for clients.
 */
public abstract class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message diagnostic text without any client data
     */
    protected DomainException(String message) {
        super(message);
    }
}
