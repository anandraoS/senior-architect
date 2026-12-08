package com.senior.pocketbank.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AccountNotFoundException;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.repository.AccountRepository;
import com.senior.pocketbank.repository.LedgerRepository;
import com.senior.pocketbank.repository.TransferRepository;

/**
 * Account reads and the lab fixture reset (architectural role: service layer; thin on purpose, it mostly forwards to the
 * concrete repositories, which is typical of layered code). Each public method is one declarative transaction.
 */
@Service
public class AccountService {

    private final AccountRepository accounts;
    private final LedgerRepository ledger;
    private final TransferRepository transfers;

    /**
     * Creates the service.
     *
     * @param accounts  account rows
     * @param ledger    ledger lines
     * @param transfers transfer rows and the id sequence (the reset clears them)
     */
    public AccountService(AccountRepository accounts, LedgerRepository ledger, TransferRepository transfers) {
        this.accounts = accounts;
        this.ledger = ledger;
        this.transfers = transfers;
    }

    /** All accounts ordered by id. */
    @Transactional(readOnly = true)
    public List<Account> list() {
        return accounts.findAll();
    }

    /**
     * One account.
     *
     * @param id a well-formed account id
     * @return the account
     * @throws AccountNotFoundException when it does not exist
     */
    @Transactional(readOnly = true)
    public Account get(String id) {
        return accounts.findById(id).orElseThrow(AccountNotFoundException::new);
    }

    /**
     * The ledger of one account, oldest line first.
     *
     * @param id a well-formed account id
     * @return the lines
     * @throws AccountNotFoundException when the account does not exist
     */
    @Transactional(readOnly = true)
    public List<LedgerEntry> ledger(String id) {
        accounts.findById(id).orElseThrow(AccountNotFoundException::new);
        return ledger.findByAccount(id);
    }

    /**
     * Lab reset: deletes every ledger line and transfer (which also deletes the stored idempotency keys), restores both
     * fixture accounts to INR 1,000.00 and restarts the transfer sequence at 1.
     *
     * @return the number of accounts after the reset
     */
    @Transactional
    public int resetFixture() {
        ledger.deleteAll();
        transfers.deleteAll();
        int count = accounts.resetFixture();
        transfers.restartSequence();
        return count;
    }
}
