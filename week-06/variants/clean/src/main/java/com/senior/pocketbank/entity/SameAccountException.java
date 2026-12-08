package com.senior.pocketbank.entity;

/** Entity ring: source and destination of a transfer are the same account. */
public final class SameAccountException extends DomainException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public SameAccountException() {
        super("source and destination account are the same");
    }
}
