package com.senior.pocketbank.domain;

/**
 * The failure thrown at an injected failure point (lab mode). It is deliberately NOT a {@link DomainException}: it is not
 * a business rule but a simulated crash in the middle of a transfer, and the whole unit of work must roll back when it
 * propagates. The web adapter answers it with 500 {@code transfer_failed} and never shows its text.
 */
public final class InjectedFailureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the failure.
     *
     * @param pointName name of the failure point that fired
     */
    public InjectedFailureException(String pointName) {
        super("injected failure at " + pointName);
    }
}
