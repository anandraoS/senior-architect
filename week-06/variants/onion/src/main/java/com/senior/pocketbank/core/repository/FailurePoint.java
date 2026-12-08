package com.senior.pocketbank.core.repository;

/** Domain-services ring: where an injected failure may strike (see {@link FaultPoint}). */
public enum FailurePoint {
    /** Nothing is armed. */
    NONE,
    /** After the debit side was applied and before the credit side. */
    AFTER_DEBIT,
    /** After both sides and both ledger lines were applied, before the transaction commits. */
    AFTER_CREDIT
}
