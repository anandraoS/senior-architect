package com.senior.pocketbank.application;

/** Application ring: a named resource does not exist (answered 404 by the web adapter). */
public final class NotFoundException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    private NotFoundException(String code, String message) {
        super(code, message);
    }

    /** No account with the given id. */
    public static NotFoundException account() {
        return new NotFoundException("account_not_found", "no such account");
    }

    /** No transfer with the given id. */
    public static NotFoundException transfer() {
        return new NotFoundException("transfer_not_found", "no such transfer");
    }
}
