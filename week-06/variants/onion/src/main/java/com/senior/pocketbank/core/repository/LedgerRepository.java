package com.senior.pocketbank.core.repository;

import java.util.List;

import com.senior.pocketbank.core.model.LedgerEntry;

/** Domain-services ring: the persistence interface for the append-only ledger. */
public interface LedgerRepository {

    /**
     * Appends one line.
     *
     * @param entry the line; its transfer must already be stored in the same unit of work
     */
    void append(LedgerEntry entry);

    /**
     * The lines of one account.
     *
     * @param accountId the account id
     * @return the lines in the order they were written (oldest first)
     */
    List<LedgerEntry> findByAccount(String accountId);

    /**
     * Counts all lines.
     *
     * @return the number of ledger lines of all accounts
     */
    long count();
}
