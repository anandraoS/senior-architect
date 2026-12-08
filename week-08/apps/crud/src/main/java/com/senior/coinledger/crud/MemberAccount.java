package com.senior.coinledger.crud;

import java.util.ArrayList;
import java.util.List;

/**
 * Role: the mutable account of one member in the CRUD baseline: ONE balance that is updated in place and ONE list of
 * {@link TransactionRecord} rows. This is the classic "current state" model: only the present is stored.
 *
 * <p>BASELINE FLAW: the balance is {@code balance = balance + points} in place and the transaction list is an ordinary mutable
 * list; the two are kept in step only by {@link LedgerService}. Nothing can answer "what was the balance at version 1" and
 * nothing proves that the rows add up to the balance. Callers must hold the monitor of the account
 * ({@code synchronized (account)}) around every read or write: that per-member lock is why this in-memory baseline has no
 * lost update (a database CRUD ledger without a lock or a version column would).
 */
public final class MemberAccount {

    private final String memberId;
    private long balance;
    private final List<TransactionRecord> transactions = new ArrayList<>();

    /**
     * Creates an empty account.
     *
     * @param memberId the member id
     */
    public MemberAccount(String memberId) {
        this.memberId = memberId;
    }

    /**
     * Returns the member id.
     *
     * @return the id
     */
    public String memberId() {
        return memberId;
    }

    /**
     * Returns the current balance.
     *
     * @return the balance
     */
    public long balance() {
        return balance;
    }

    /**
     * Updates the balance in place (BASELINE FLAW: the previous value is gone).
     *
     * @param delta the signed change
     */
    public void addToBalance(long delta) {
        balance = balance + delta;
    }

    /**
     * Returns the LIVE mutable list of rows (BASELINE FLAW: no copy, no immutability).
     *
     * @return the rows in version order
     */
    public List<TransactionRecord> transactions() {
        return transactions;
    }

    /**
     * Returns the version of the account: the number of rows.
     *
     * @return the row count
     */
    public int version() {
        return transactions.size();
    }
}
