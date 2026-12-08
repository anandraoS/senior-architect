package com.senior.pocketbank.usecase;

import java.util.List;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.Direction;
import com.senior.pocketbank.entity.LedgerEntry;

/**
 * Use-case ring, interactor: the audit summary. {@code balanced} is true when (1) the balances add up to the opening total,
 * (2) the ledger has exactly two lines per transfer and (3) for every account opening + credits - debits equals its balance.
 *
 * <p>The reads run inside one {@link TransactionBoundary} unit. In memory that is one consistent view under the global
 * lock; with PostgreSQL's default READ COMMITTED level each statement still sees the latest commit, so the summary is
 * exact only while no transfer is running (the lab reads it between runs).
 */
public final class GetAuditSummary {

    private final AccountGateway accounts;
    private final TransferGateway transfers;
    private final LedgerGateway ledger;
    private final TransactionBoundary transactions;

    /**
     * Creates the interactor.
     *
     * @param accounts     account gateway
     * @param transfers    transfer gateway
     * @param ledger       ledger gateway
     * @param transactions the transaction scope
     */
    public GetAuditSummary(AccountGateway accounts, TransferGateway transfers, LedgerGateway ledger,
                           TransactionBoundary transactions) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.transactions = transactions;
    }

    /**
     * Computes the summary.
     *
     * @return the summary
     */
    public AuditResponse execute() {
        return transactions.execute(this::summarise);
    }

    private AuditResponse summarise() {
        List<Account> all = accounts.findAll();
        long total = 0L;
        long opening = 0L;
        boolean everyAccountReconciles = true;
        for (Account account : all) {
            total += account.balanceMinor();
            opening += account.openingMinor();
            long credits = 0L;
            long debits = 0L;
            for (LedgerEntry entry : ledger.findByAccount(account.id())) {
                if (entry.direction() == Direction.CREDIT) {
                    credits += entry.amountMinor();
                } else {
                    debits += entry.amountMinor();
                }
            }
            if (account.openingMinor() + credits - debits != account.balanceMinor()) {
                everyAccountReconciles = false;
            }
        }
        long transferCount = transfers.countTransfers();
        long entryCount = ledger.countEntries();
        boolean balanced = total == opening && entryCount == 2 * transferCount && everyAccountReconciles;
        return new AuditResponse(all.size(), total, opening, balanced, transferCount, entryCount);
    }
}
