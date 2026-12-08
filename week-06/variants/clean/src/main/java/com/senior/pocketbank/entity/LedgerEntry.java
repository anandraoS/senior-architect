package com.senior.pocketbank.entity;

import java.util.Objects;

/**
 * Entity ring: one line of the append-only ledger of an account.
 *
 * @param transferId        the transfer that wrote the line
 * @param accountId         the account the line belongs to
 * @param direction         DEBIT or CREDIT
 * @param amountMinor       positive amount in minor units
 * @param balanceAfterMinor the account balance right after the line, never negative
 */
public record LedgerEntry(String transferId, String accountId, Direction direction, long amountMinor, long balanceAfterMinor) {

    /** Validates the invariants. */
    public LedgerEntry {
        Objects.requireNonNull(transferId, "transferId");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(direction, "direction");
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        if (balanceAfterMinor < 0) {
            throw new IllegalArgumentException("balance after must not be negative");
        }
    }

    /**
     * Builds the debit line of a transfer.
     *
     * @param transferId        the transfer
     * @param accountId         the source account
     * @param amountMinor       the amount
     * @param balanceAfterMinor the source balance after the debit
     * @return the line
     */
    public static LedgerEntry debit(String transferId, String accountId, long amountMinor, long balanceAfterMinor) {
        return new LedgerEntry(transferId, accountId, Direction.DEBIT, amountMinor, balanceAfterMinor);
    }

    /**
     * Builds the credit line of a transfer.
     *
     * @param transferId        the transfer
     * @param accountId         the destination account
     * @param amountMinor       the amount
     * @param balanceAfterMinor the destination balance after the credit
     * @return the line
     */
    public static LedgerEntry credit(String transferId, String accountId, long amountMinor, long balanceAfterMinor) {
        return new LedgerEntry(transferId, accountId, Direction.CREDIT, amountMinor, balanceAfterMinor);
    }
}
