package com.senior.pocketbank.entity;

/** Entity ring: an account id does not match the account id format (a read request judged it malformed). */
public final class InvalidAccountIdException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InvalidAccountIdException() {
        super("account id has an invalid format");
    }
}
