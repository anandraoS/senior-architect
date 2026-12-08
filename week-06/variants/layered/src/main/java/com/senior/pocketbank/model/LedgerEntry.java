package com.senior.pocketbank.model;

/**
 * One line of an account's ledger (architectural role: anemic entity).
 *
 * @param transferId        the transfer that wrote the line
 * @param direction         DEBIT or CREDIT
 * @param amountMinor       amount in minor units, always positive
 * @param balanceAfterMinor the account balance right after the line
 */
public record LedgerEntry(String transferId, Direction direction, long amountMinor, long balanceAfterMinor) {
}
