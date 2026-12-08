package com.senior.pocketbank.application.port.out;

/** The places of a transfer where the lab can inject a failure (see {@link FaultPort}). */
public enum FailurePoint {
    /** No failure. */
    NONE,
    /** After the debit side was applied and before the credit side. */
    AFTER_DEBIT,
    /** After both sides and both ledger lines were applied, before the transaction commits. */
    AFTER_CREDIT
}
