package com.senior.coinledger.domain;

/**
 * Base type of every business-rule violation of the wallet aggregate (domain exception, unchecked).
 *
 * <p>A domain exception means "the command was understood but the rules forbid it". It never carries an infrastructure
 * cause; the web layer maps each subclass to one HTTP status and error code.
 */
public abstract class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a human readable text (never a secret, never a stack)
     */
    protected DomainException(String message) {
        super(message);
    }
}
