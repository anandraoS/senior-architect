package com.senior.pocketbank.core.model;

/** Domain model (centre ring): source and target of a transfer are the same account. */
public final class SameAccountException extends DomainException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param accountId the account that was named twice
     */
    public SameAccountException(String accountId) {
        super("source and target are both " + accountId);
    }
}
