package com.senior.pocketbank.entity;

/** Entity ring: the transfer amount is outside the allowed range of 1 to 100000000 minor units. */
public final class InvalidAmountException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InvalidAmountException() {
        super("amount is outside the allowed range");
    }
}
