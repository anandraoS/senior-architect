package com.senior.pocketbank.entity;

/** Entity ring: the balance of the source account is below the amount to debit. */
public final class InsufficientFundsException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InsufficientFundsException() {
        super("balance is below the amount");
    }
}
