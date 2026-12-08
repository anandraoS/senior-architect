package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;

import java.util.List;

/**
 * Application service implementing {@link AuditUseCase}. It only reads; the consistent snapshot comes from the read-only
 * transaction that the composition root puts around the input port ({@code TransactionalAuditUseCase}).
 */
public class AuditService implements AuditUseCase {

    private final LoadAccountsPort accounts;
    private final TransferStorePort transfers;
    private final LedgerPort ledger;

    /**
     * Creates the service.
     *
     * @param accounts  account reading port
     * @param transfers transfer store port
     * @param ledger    ledger port
     */
    public AuditService(LoadAccountsPort accounts, TransferStorePort transfers, LedgerPort ledger) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
    }

    @Override
    public Summary summary() {
        List<Account> all = accounts.findAllAccounts();
        long total = 0;
        long opening = 0;
        boolean everyAccountAgrees = true;
        for (Account account : all) {
            total += account.balanceMinor();
            opening += account.openingMinor();
            long credits = 0;
            long debits = 0;
            for (LedgerEntry entry : ledger.findByAccount(account.id())) {
                if (entry.direction() == LedgerEntry.Direction.CREDIT) {
                    credits += entry.amountMinor();
                } else {
                    debits += entry.amountMinor();
                }
            }
            if (account.openingMinor() + credits - debits != account.balanceMinor()) {
                everyAccountAgrees = false;
            }
        }
        long transferCount = transfers.countTransfers();
        long entryCount = ledger.countEntries();
        boolean balanced = total == opening && entryCount == 2 * transferCount && everyAccountAgrees;
        return new Summary(all.size(), total, opening, balanced, transferCount, entryCount);
    }
}
