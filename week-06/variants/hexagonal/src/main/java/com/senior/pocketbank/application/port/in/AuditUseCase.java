package com.senior.pocketbank.application.port.in;

/** Input port (driving side): the consistency report of the whole ledger. */
public interface AuditUseCase {

    /**
     * Computes the audit summary. The composition root runs it inside a read-only transaction so that all numbers come
     * from one consistent state.
     *
     * @return the summary
     */
    Summary summary();

    /**
     * Audit summary.
     *
     * @param accounts         number of accounts
     * @param totalMinor       sum of all balances
     * @param openingTotalMinor sum of all opening balances
     * @param balanced         total equals opening total, ledger entries are twice the transfers, and every account
     *                         satisfies {@code opening + credits - debits == balance}
     * @param transfers        number of transfers
     * @param ledgerEntries    number of ledger lines
     */
    record Summary(long accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                   long ledgerEntries) {
    }
}
