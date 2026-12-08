package com.senior.pocketbank.service;

/**
 * Where the lab can make a transfer fail (architectural role: value type of the service layer, shared by the fault seam
 * and the lab endpoint). {@code NONE} never fails.
 */
public enum FailurePoint {
    /** No injected failure. */
    NONE,
    /** After the debit side was applied and before the credit side. */
    AFTER_DEBIT,
    /** After both sides and both ledger lines were applied, before the transaction commits. */
    AFTER_CREDIT
}
