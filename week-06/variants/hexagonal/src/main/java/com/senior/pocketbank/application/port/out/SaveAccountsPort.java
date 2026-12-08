package com.senior.pocketbank.application.port.out;

import com.senior.pocketbank.domain.Account;

/** Output port (driven side): writing account balances. Implemented by the persistence adapters. */
public interface SaveAccountsPort {

    /**
     * Stores the new balance of an existing account.
     *
     * @param account the account with its new balance
     */
    void saveAccount(Account account);
}
