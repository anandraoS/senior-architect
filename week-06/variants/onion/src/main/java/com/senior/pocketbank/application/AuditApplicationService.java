package com.senior.pocketbank.application;

import java.util.List;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Application service (second ring): the books check. It reads inside one read-only unit of work, so a transfer that is
 * half applied in another thread can never make the books look unbalanced.
 */
public final class AuditApplicationService {

    private final UnitOfWork unitOfWork;
    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerRepository ledger;

    /**
     * Creates the service.
     *
     * @param unitOfWork transaction boundary, an interface of the domain ring
     * @param accounts   account persistence interface
     * @param transfers  transfer persistence interface
     * @param ledger     ledger persistence interface
     */
    public AuditApplicationService(UnitOfWork unitOfWork, AccountRepository accounts, TransferRepository transfers,
                                   LedgerRepository ledger) {
        this.unitOfWork = unitOfWork;
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
    }

    /**
     * Computes the audit summary. {@code balanced} is true when the balances add up to the opening total, the ledger has
     * exactly two lines per transfer, and every account satisfies {@code opening + credits - debits == balance}.
     *
     * @return the summary
     */
    public AuditSummary summary() {
        return unitOfWork.inReadOnlyTransaction(() -> {
            List<Account> all = accounts.findAll();
            long total = 0;
            long opening = 0;
            boolean everyAccountAddsUp = true;
            for (Account account : all) {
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
                    everyAccountAddsUp = false;
                }
                total += account.balanceMinor();
                opening += account.openingMinor();
            }
            long transferCount = transfers.count();
            long entryCount = ledger.count();
            boolean balanced = total == opening && entryCount == 2 * transferCount && everyAccountAddsUp;
            return new AuditSummary(all.size(), total, opening, balanced, transferCount, entryCount);
        });
    }
}
