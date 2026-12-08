package com.senior.pocketbank.entity;

/** Entity ring: the account does not exist (also raised for ids that cannot exist). */
public final class AccountNotFoundException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public AccountNotFoundException() {
        super("account not found");
    }
}
