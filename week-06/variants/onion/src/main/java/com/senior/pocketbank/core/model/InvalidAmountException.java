package com.senior.pocketbank.core.model;

/** Domain model (centre ring): the amount is outside 1..100000000 minor units. */
public final class InvalidAmountException extends DomainException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param amountMinor the rejected amount
     */
    public InvalidAmountException(long amountMinor) {
        super("amount " + amountMinor + " is outside the allowed range");
    }
}
