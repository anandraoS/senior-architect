package com.senior.pocketbank.entity;

/** Entity ring: no transfer is stored under the requested id (also raised for ids that cannot exist). */
public final class TransferNotFoundException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public TransferNotFoundException() {
        super("transfer not found");
    }
}
