package com.senior.pocketbank.usecase;

import java.util.List;

/**
 * Use-case ring, interactor: list all accounts. Query use cases return a response model (or throw a domain exception); only
 * the transfer, which has three possible outcomes, goes through an output boundary and a presenter.
 */
public final class GetAccounts {

    private final AccountGateway accounts;

    /**
     * Creates the interactor.
     *
     * @param accounts account gateway
     */
    public GetAccounts(AccountGateway accounts) {
        this.accounts = accounts;
    }

    /**
     * Lists the accounts.
     *
     * @return all accounts, ascending by id
     */
    public List<AccountResponse> execute() {
        return accounts.findAll().stream().map(AccountResponse::from).toList();
    }
}
