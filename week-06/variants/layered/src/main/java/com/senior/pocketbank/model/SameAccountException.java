package com.senior.pocketbank.model;

/** Source and destination are the same account; maps to 422 {@code same_account}. */
public class SameAccountException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public SameAccountException() {
        super("fromAccount and toAccount must be different accounts");
    }
}
