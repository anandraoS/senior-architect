package com.senior.pocketbank.model;

/** Side of a ledger entry (architectural role: passive value of the model package). */
public enum Direction {
    /** Money leaves the account. */
    DEBIT,
    /** Money arrives in the account. */
    CREDIT
}
