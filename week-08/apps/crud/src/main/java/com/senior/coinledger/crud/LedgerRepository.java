package com.senior.coinledger.crud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

/**
 * Role: the in-memory store of the CRUD baseline: a map from member id to its mutable {@link MemberAccount} and the global
 * counter of transaction ids ({@code TX-000001}, restarted by {@link #reset()}). Memory only: nothing survives a restart.
 *
 * <p>BASELINE FLAW: the store hands out the live mutable account objects; the only protection is the per-account
 * {@code synchronized} block in {@link LedgerService}.
 */
@Repository
public class LedgerRepository {

    private final Map<String, MemberAccount> accounts = new ConcurrentHashMap<>();
    private final AtomicLong transactionCounter = new AtomicLong();

    /**
     * Finds an account.
     *
     * @param memberId the member id
     * @return the live account, or null when the member has no transactions yet
     */
    public MemberAccount find(String memberId) {
        return accounts.get(memberId);
    }

    /**
     * Finds an account or creates an empty one (the first earn creates the member).
     *
     * @param memberId the member id
     * @return the live account
     */
    public MemberAccount findOrCreate(String memberId) {
        return accounts.computeIfAbsent(memberId, MemberAccount::new);
    }

    /**
     * Returns every member id (unsorted).
     *
     * @return a copy of the ids
     */
    public List<String> memberIds() {
        return new ArrayList<>(accounts.keySet());
    }

    /**
     * Returns every account (unsorted).
     *
     * @return a copy of the list of live accounts
     */
    public List<MemberAccount> allAccounts() {
        return new ArrayList<>(accounts.values());
    }

    /**
     * Takes the next transaction id.
     *
     * @return {@code TX-} plus six digits from the global counter
     */
    public String nextTransactionId() {
        return String.format(Locale.ROOT, "TX-%06d", transactionCounter.incrementAndGet());
    }

    /** Clears every account and restarts the transaction counter (lab reset). */
    public void reset() {
        accounts.clear();
        transactionCounter.set(0);
    }
}
