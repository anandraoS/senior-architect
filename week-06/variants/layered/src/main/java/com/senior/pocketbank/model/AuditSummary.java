package com.senior.pocketbank.model;

/**
 * Result of the audit (architectural role: passive read model).
 *
 * @param accounts          number of accounts
 * @param totalMinor        sum of all balances
 * @param openingTotalMinor sum of all opening balances
 * @param balanced          total equals opening total, the ledger holds exactly two lines per transfer, and for every
 *                          account opening + credits - debits equals its balance
 * @param transfers         number of stored transfers
 * @param ledgerEntries     number of ledger lines
 */
public record AuditSummary(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                           long ledgerEntries) {
}
