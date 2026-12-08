package com.senior.pocketbank.entity;

/** Entity ring: the side of a ledger entry. A transfer writes one DEBIT (source) and one CREDIT (destination). */
public enum Direction {
    /** Money leaves the account. */
    DEBIT,
    /** Money enters the account. */
    CREDIT
}
