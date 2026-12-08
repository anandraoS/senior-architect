package com.senior.pocketbank.model;

/** The account does not exist (or its id is ill-formed); maps to 404 {@code account_not_found}. */
public class AccountNotFoundException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception; the id is deliberately not echoed. */
    public AccountNotFoundException() {
        super("the account does not exist");
    }
}
