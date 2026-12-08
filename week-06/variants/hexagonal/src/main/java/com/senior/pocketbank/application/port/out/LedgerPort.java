package com.senior.pocketbank.application.port.out;

import com.senior.pocketbank.domain.LedgerEntry;

import java.util.List;

/** Output port (driven side): the append-only ledger. */
public interface LedgerPort {

    /**
     * Appends one line. Must be called inside the unit of work.
     *
     * @param entry the line
     */
    void append(LedgerEntry entry);

    /**
     * The lines of one account in the order they were written (oldest first).
     *
     * @param accountId the account
     * @return the lines
     */
    List<LedgerEntry> findByAccount(String accountId);

    /**
     * Number of ledger lines.
     *
     * @return the count
     */
    long countEntries();
}
