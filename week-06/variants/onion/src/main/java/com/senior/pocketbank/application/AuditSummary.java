package com.senior.pocketbank.application;

/**
 * Application ring DTO: the result of the books check (component order = contract field order).
 *
 * @param accounts          number of accounts
 * @param totalMinor        sum of all balances
 * @param openingTotalMinor sum of all opening balances
 * @param balanced          true when the totals match, the ledger has two lines per transfer, and for every account
 *                          {@code opening + credits - debits == balance}
 * @param transfers         number of stored transfers
 * @param ledgerEntries     number of ledger lines
 */
public record AuditSummary(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                           long ledgerEntries) {
}
