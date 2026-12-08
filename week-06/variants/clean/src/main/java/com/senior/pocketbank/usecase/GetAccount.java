package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.Identifiers;
import com.senior.pocketbank.entity.InvalidAccountIdException;

/** Use-case ring, interactor: read one account. */
public final class GetAccount {

    private final AccountGateway accounts;

    /**
     * Creates the interactor.
     *
     * @param accounts account gateway
     */
    public GetAccount(AccountGateway accounts) {
        this.accounts = accounts;
    }

    /**
     * Reads one account.
     *
     * @param id the account id as sent by the client
     * @return the account
     * @throws InvalidAccountIdException when the id has a wrong format
     * @throws AccountNotFoundException  when no such account exists
     */
    public AccountResponse execute(String id) {
        if (!Identifiers.isAccountId(id)) {
            throw new InvalidAccountIdException();
        }
        return accounts.findById(id).map(AccountResponse::from).orElseThrow(AccountNotFoundException::new);
    }
}
