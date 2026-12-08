package com.senior.pocketbank.usecase;

/**
 * Use-case ring, response model of {@link GetAuditSummary}.
 *
 * @param accounts          number of accounts
 * @param totalMinor        sum of all balances
 * @param openingTotalMinor sum of all opening balances
 * @param balanced          true when money is conserved, the ledger has two lines per transfer and every account reconciles
 * @param transfers         number of stored transfers
 * @param ledgerEntries     number of ledger lines
 */
public record AuditResponse(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                            long ledgerEntries) {
}
