package com.senior.pocketbank.usecase;

import java.util.List;

import com.senior.pocketbank.entity.LedgerEntry;

/** Use-case ring, gateway port: the append-only ledger. */
public interface LedgerGateway {

    /**
     * Appends one line.
     *
     * @param entry the line
     */
    void append(LedgerEntry entry);

    /**
     * The lines of one account.
     *
     * @param accountId the account id
     * @return the lines in the order they were written, oldest first
     */
    List<LedgerEntry> findByAccount(String accountId);

    /**
     * Counts all lines of all accounts.
     *
     * @return the number of ledger entries
     */
    long countEntries();
}
