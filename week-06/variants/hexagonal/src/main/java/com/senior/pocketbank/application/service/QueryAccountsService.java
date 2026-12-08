package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.TransferPolicy;

import java.util.List;

/** Application service implementing {@link QueryAccountsUseCase}. Plain class; reads through output ports only. */
public class QueryAccountsService implements QueryAccountsUseCase {

    private final LoadAccountsPort accounts;
    private final LedgerPort ledger;

    /**
     * Creates the service.
     *
     * @param accounts account reading port
     * @param ledger   ledger port
     */
    public QueryAccountsService(LoadAccountsPort accounts, LedgerPort ledger) {
        this.accounts = accounts;
        this.ledger = ledger;
    }

    @Override
    public List<AccountView> listAccounts() {
        return accounts.findAllAccounts().stream().map(Views::account).toList();
    }

    @Override
    public AccountView getAccount(String id) {
        return Views.account(require(id));
    }

    @Override
    public LedgerView getLedger(String id) {
        Account account = require(id);
        List<LedgerEntryView> entries = ledger.findByAccount(account.id()).stream().map(Views::entry).toList();
        return new LedgerView(account.id(), entries);
    }

    private Account require(String id) {
        TransferPolicy.requireValidAccountId(id);
        return accounts.findAccount(id).orElseThrow(DomainException.AccountNotFound::new);
    }
}
