package com.senior.pocketbank.domain;

/**
 * Domain entity: one line of the ledger (double entry: every transfer writes one DEBIT and one CREDIT).
 *
 * @param transferId        the transfer that caused the line
 * @param accountId         the account the line belongs to
 * @param direction         DEBIT (money left the account) or CREDIT (money arrived)
 * @param amountMinor       amount in minor units, always positive
 * @param balanceAfterMinor the account balance right after the line
 */
public record LedgerEntry(String transferId, String accountId, Direction direction, long amountMinor,
                          long balanceAfterMinor) {

    /** Side of a ledger line. */
    public enum Direction {
        /** Money left the account. */
        DEBIT,
        /** Money arrived in the account. */
        CREDIT
    }

    /**
     * The DEBIT line for an account that has just been debited.
     *
     * @param transferId  the transfer id
     * @param debited     the account AFTER the debit
     * @param amountMinor the debited amount
     * @return the ledger line
     */
    public static LedgerEntry debit(String transferId, Account debited, long amountMinor) {
        return new LedgerEntry(transferId, debited.id(), Direction.DEBIT, amountMinor, debited.balanceMinor());
    }

    /**
     * The CREDIT line for an account that has just been credited.
     *
     * @param transferId  the transfer id
     * @param credited    the account AFTER the credit
     * @param amountMinor the credited amount
     * @return the ledger line
     */
    public static LedgerEntry credit(String transferId, Account credited, long amountMinor) {
        return new LedgerEntry(transferId, credited.id(), Direction.CREDIT, amountMinor, credited.balanceMinor());
    }
}
