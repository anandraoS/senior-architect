package com.senior.pocketbank.domain;

/** Where a lab transfer throws {@link InjectedFailureException}, inside the transaction. */
public enum FailAt {
    NONE,
    AFTER_DEBIT,
    AFTER_CREDIT,
    AFTER_LEDGER
}
