package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.QueryAccountsUseCase.AccountView;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase.LedgerEntryView;
import com.senior.pocketbank.application.port.in.TransferView;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.time.format.DateTimeFormatter;

/**
 * Mapping from domain entities to the result models of the input ports (the single place where the contract's status text
 * and timestamp format are produced).
 */
final class Views {

    private Views() {
    }

    static TransferView transfer(Transfer t) {
        return new TransferView(t.id(), t.fromAccount(), t.toAccount(), t.amountMinor(), "COMPLETED",
                t.fromBalanceMinor(), t.toBalanceMinor(), DateTimeFormatter.ISO_INSTANT.format(t.createdAt()));
    }

    static AccountView account(Account a) {
        return new AccountView(a.id(), a.holder(), TransferPolicy.CURRENCY, a.balanceMinor());
    }

    static LedgerEntryView entry(LedgerEntry e) {
        return new LedgerEntryView(e.transferId(), e.direction().name(), e.amountMinor(), e.balanceAfterMinor());
    }
}
