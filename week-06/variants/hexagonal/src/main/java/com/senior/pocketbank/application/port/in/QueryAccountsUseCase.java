package com.senior.pocketbank.application.port.in;

import java.util.List;

/** Input port (driving side): read accounts and their ledgers. */
public interface QueryAccountsUseCase {

    /**
     * All accounts ordered by id.
     *
     * @return the accounts
     */
    List<AccountView> listAccounts();

    /**
     * One account.
     *
     * @param id the account id as sent by the client
     * @return the account
     * @throws com.senior.pocketbank.domain.DomainException.InvalidAccountId when the id has the wrong format
     * @throws com.senior.pocketbank.domain.DomainException.AccountNotFound  when no such account exists
     */
    AccountView getAccount(String id);

    /**
     * The ledger of one account, oldest line first.
     *
     * @param id the account id as sent by the client
     * @return the ledger
     * @throws com.senior.pocketbank.domain.DomainException.InvalidAccountId when the id has the wrong format
     * @throws com.senior.pocketbank.domain.DomainException.AccountNotFound  when no such account exists
     */
    LedgerView getLedger(String id);

    /**
     * An account as the outside world sees it.
     *
     * @param id           account id
     * @param holder       holder name
     * @param currency     always {@code INR}
     * @param balanceMinor balance in minor units
     */
    record AccountView(String id, String holder, String currency, long balanceMinor) {
    }

    /**
     * One ledger line.
     *
     * @param transferId        causing transfer
     * @param direction         {@code DEBIT} or {@code CREDIT}
     * @param amountMinor       amount in minor units
     * @param balanceAfterMinor balance right after the line
     */
    record LedgerEntryView(String transferId, String direction, long amountMinor, long balanceAfterMinor) {
    }

    /**
     * The ledger of one account.
     *
     * @param accountId the account
     * @param entries   its lines, oldest first
     */
    record LedgerView(String accountId, List<LedgerEntryView> entries) {
    }
}
