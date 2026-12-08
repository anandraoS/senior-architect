package com.senior.pocketbank.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AuditSummary;
import com.senior.pocketbank.model.LedgerTotals;
import com.senior.pocketbank.repository.AccountRepository;
import com.senior.pocketbank.repository.LedgerRepository;
import com.senior.pocketbank.repository.TransferRepository;

/**
 * The audit (architectural role: service layer). It reads several tables, so it runs in ONE read-only transaction at
 * REPEATABLE READ: all its statements see the same snapshot, and a transfer committing in the middle can never make a
 * correct database look unbalanced.
 */
@Service
public class AuditService {

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerRepository ledger;

    /**
     * Creates the service.
     *
     * @param accounts  account rows
     * @param transfers transfer rows
     * @param ledger    ledger lines
     */
    public AuditService(AccountRepository accounts, TransferRepository transfers, LedgerRepository ledger) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
    }

    /**
     * Computes the audit summary: the total equals the opening total, the ledger holds two lines per transfer, and for
     * every account opening + credits - debits equals its balance.
     *
     * @return the summary
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AuditSummary summary() {
        List<Account> all = accounts.findAll();
        long total = 0L;
        long opening = 0L;
        for (Account account : all) {
            total += account.balanceMinor();
            opening += account.openingMinor();
        }
        long transferCount = transfers.count();
        long ledgerCount = ledger.count();

        Map<String, LedgerTotals> totals = new HashMap<>();
        for (LedgerTotals line : ledger.totalsByAccount()) {
            totals.put(line.accountId(), line);
        }
        boolean perAccount = true;
        for (Account account : all) {
            LedgerTotals t = totals.get(account.id());
            long credits = t == null ? 0L : t.creditsMinor();
            long debits = t == null ? 0L : t.debitsMinor();
            if (account.openingMinor() + credits - debits != account.balanceMinor()) {
                perAccount = false;
            }
        }
        boolean balanced = total == opening && ledgerCount == 2 * transferCount && perAccount;
        return new AuditSummary(all.size(), total, opening, balanced, transferCount, ledgerCount);
    }
}
