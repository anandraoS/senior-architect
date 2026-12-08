package com.senior.pocketbank.model;

/** The transfer does not exist (or its id is ill-formed); maps to 404 {@code transfer_not_found}. */
public class TransferNotFoundException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception; the id is deliberately not echoed. */
    public TransferNotFoundException() {
        super("the transfer does not exist");
    }
}
