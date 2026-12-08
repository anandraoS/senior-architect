package com.senior.pocketbank.infrastructure.persistence.memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.TreeMap;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DemoAccounts;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.Transfer;

/**
 * Infrastructure (memory adapter): the whole mutable state of the in-memory persistence in one object, so a snapshot is
 * one {@link #copy()} and a rollback is one reference replacement. The stored values are immutable records, so copying the
 * containers is a deep copy of everything that can change. Package-private; guarded by {@link MemoryStore}'s lock.
 */
final class MemoryState {

    /** Accounts by id, iterated in id order. */
    final TreeMap<String, Account> accounts = new TreeMap<>();
    /** Transfers by transfer id. */
    final HashMap<String, Transfer> transfersById = new HashMap<>();
    /** Transfers by idempotency key. */
    final HashMap<String, Transfer> transfersByKey = new HashMap<>();
    /** The ledger of all accounts in the order the lines were written. */
    final ArrayList<LedgerEntry> ledger = new ArrayList<>();
    /** The last transfer number issued (part of the snapshot, so a rollback gives the number back). */
    long sequence;

    /** The demo state: the fixture accounts, nothing else, sequence at 0 (the first id issued is 1). */
    static MemoryState fixture() {
        MemoryState state = new MemoryState();
        for (Account account : DemoAccounts.fixture()) {
            state.accounts.put(account.id(), account);
        }
        return state;
    }

    /** An independent copy of every container and of the sequence. */
    MemoryState copy() {
        MemoryState copy = new MemoryState();
        copy.accounts.putAll(accounts);
        copy.transfersById.putAll(transfersById);
        copy.transfersByKey.putAll(transfersByKey);
        copy.ledger.addAll(ledger);
        copy.sequence = sequence;
        return copy;
    }
}
