package com.senior.pocketbank.model;

/** The source account holds less than the amount; maps to 422 {@code insufficient_funds}. */
public class InsufficientFundsException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InsufficientFundsException() {
        super("the source account has insufficient funds");
    }
}
