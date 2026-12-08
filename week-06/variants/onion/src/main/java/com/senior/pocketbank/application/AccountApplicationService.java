package com.senior.pocketbank.application;

import java.util.List;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Application service (second ring): the read use cases for accounts and their ledgers. Reads run in a read-only unit of
 * work so one request sees one consistent state; they use the same repository interfaces as the transfer.
 */
public final class AccountApplicationService {

    private final UnitOfWork unitOfWork;
    private final AccountRepository accounts;
    private final LedgerRepository ledger;

    /**
     * Creates the service.
     *
     * @param unitOfWork transaction boundary, an interface of the domain ring
     * @param accounts   account persistence interface
     * @param ledger     ledger persistence interface
     */
    public AccountApplicationService(UnitOfWork unitOfWork, AccountRepository accounts, LedgerRepository ledger) {
        this.unitOfWork = unitOfWork;
        this.accounts = accounts;
        this.ledger = ledger;
    }

    /**
     * Lists all accounts.
     *
     * @return the accounts ordered by id
     */
    public List<AccountView> list() {
        return unitOfWork.inReadOnlyTransaction(
                () -> accounts.findAll().stream().map(AccountApplicationService::toAccountView).toList());
    }

    /**
     * Reads one account.
     *
     * @param id the account id, any text
     * @return the account
     * @throws InvalidInputException when the id is malformed
     * @throws NotFoundException     when no such account exists
     */
    public AccountView get(String id) {
        requireValidId(id);
        return unitOfWork.inReadOnlyTransaction(() -> accounts.findById(id)
                .map(AccountApplicationService::toAccountView)
                .orElseThrow(NotFoundException::account));
    }

    /**
     * Reads the ledger of one account.
     *
     * @param id the account id, any text
     * @return the ledger lines, oldest first
     * @throws InvalidInputException when the id is malformed
     * @throws NotFoundException     when no such account exists
     */
    public LedgerView ledger(String id) {
        requireValidId(id);
        return unitOfWork.inReadOnlyTransaction(() -> {
            if (accounts.findById(id).isEmpty()) {
                throw NotFoundException.account();
            }
            List<LedgerEntryView> entries = ledger.findByAccount(id).stream()
                    .map(AccountApplicationService::toEntryView)
                    .toList();
            return new LedgerView(id, entries);
        });
    }

    private static void requireValidId(String id) {
        if (!Account.isValidId(id)) {
            throw InvalidInputException.invalidAccountId();
        }
    }

    private static AccountView toAccountView(Account account) {
        return new AccountView(account.id(), account.holder(), Account.CURRENCY, account.balanceMinor());
    }

    private static LedgerEntryView toEntryView(LedgerEntry entry) {
        return new LedgerEntryView(entry.transferId(), entry.direction().name(), entry.amountMinor(),
                entry.balanceAfterMinor());
    }
}
