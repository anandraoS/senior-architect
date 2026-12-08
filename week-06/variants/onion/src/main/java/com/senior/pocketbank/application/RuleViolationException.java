package com.senior.pocketbank.application;

/** Application ring: a well-formed request breaks a business rule (answered 422 by the web adapter). */
public final class RuleViolationException extends ApplicationException {

    private static final long serialVersionUID = 1L;

    private RuleViolationException(String code, String message) {
        super(code, message);
    }

    /** Amount outside 1..100000000 minor units. */
    public static RuleViolationException invalidAmount() {
        return new RuleViolationException("invalid_amount", "the amount must be between 1 and 100000000 minor units");
    }

    /** Source and target are the same account. */
    public static RuleViolationException sameAccount() {
        return new RuleViolationException("same_account", "the source and target accounts must differ");
    }

    /** The source balance is below the amount. */
    public static RuleViolationException insufficientFunds() {
        return new RuleViolationException("insufficient_funds", "the source account balance is below the amount");
    }

    /** The idempotency key was already used for a different request. */
    public static RuleViolationException idempotencyKeyReused() {
        return new RuleViolationException("idempotency_key_reused",
                "the Idempotency-Key was already used for a different request");
    }
}
