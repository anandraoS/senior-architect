package com.senior.pocketbank.usecase;

/**
 * Use-case ring: the two places in a transfer where a lab can inject a failure. The use case announces them through the
 * {@link FaultPoint} seam; it neither knows nor cares who answers.
 */
public enum FailurePoint {
    /** No failure is armed. */
    NONE,
    /** After the debit was applied and before the credit. */
    AFTER_DEBIT,
    /** After both sides and both ledger entries were applied, before the transaction would commit. */
    AFTER_CREDIT
}
