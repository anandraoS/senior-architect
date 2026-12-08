package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.Identifiers;
import com.senior.pocketbank.entity.InvalidAccountIdException;

/** Use-case ring, interactor: read the ledger of one account. */
public final class GetLedger {

    private final AccountGateway accounts;
    private final LedgerGateway ledger;

    /**
     * Creates the interactor.
     *
     * @param accounts account gateway (to tell an unknown account from an empty ledger)
     * @param ledger   ledger gateway
     */
    public GetLedger(AccountGateway accounts, LedgerGateway ledger) {
        this.accounts = accounts;
        this.ledger = ledger;
    }

    /**
     * Reads the ledger.
     *
     * @param accountId the account id as sent by the client
     * @return the lines, oldest first
     * @throws InvalidAccountIdException when the id has a wrong format
     * @throws AccountNotFoundException  when no such account exists
     */
    public LedgerResponse execute(String accountId) {
        if (!Identifiers.isAccountId(accountId)) {
            throw new InvalidAccountIdException();
        }
        if (accounts.findById(accountId).isEmpty()) {
            throw new AccountNotFoundException();
        }
        return new LedgerResponse(accountId, ledger.findByAccount(accountId));
    }
}
