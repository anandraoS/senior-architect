package com.senior.pocketbank.core.model;

/**
 * Domain model (centre ring): one line of the double-entry ledger. A transfer writes exactly two lines, one DEBIT on the
 * source account and one CREDIT on the target account.
 *
 * @param transferId        the transfer that wrote the line
 * @param accountId         the account the line belongs to
 * @param direction         DEBIT or CREDIT
 * @param amountMinor       the amount in minor units, positive
 * @param balanceAfterMinor the account balance right after the line was applied
 */
public record LedgerEntry(String transferId, String accountId, Direction direction, long amountMinor,
                          long balanceAfterMinor) {

    /** Side of a ledger line. */
    public enum Direction {
        /** Money leaves the account. */
        DEBIT,
        /** Money enters the account. */
        CREDIT
    }
}
