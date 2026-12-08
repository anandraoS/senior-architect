package com.senior.pocketbank.adapter.out.persistence.memory;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.Fixture;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The whole mutable state of the memory adapters in one object, so that a snapshot is one deep copy and a rollback is one
 * reference swap. Package-private: only the memory adapters and their {@link MemoryStore} touch it. The entities are
 * immutable records, so copying the maps and the list IS a deep copy.
 */
final class MemoryState {

    /** Accounts ordered by id. */
    final Map<String, Account> accounts = new TreeMap<>();
    /** Transfers in creation order. */
    final Map<String, Transfer> transfersById = new LinkedHashMap<>();
    /** Transfer id by idempotency key. */
    final Map<String, String> transferIdByKey = new HashMap<>();
    /** Ledger lines in the order they were written. */
    final List<LedgerEntry> ledger = new ArrayList<>();
    /** Last transfer sequence number handed out. */
    long sequence;

    /** A state holding only the fixture accounts. */
    static MemoryState fixture() {
        MemoryState state = new MemoryState();
        for (Account account : Fixture.accounts()) {
            state.accounts.put(account.id(), account);
        }
        return state;
    }

    /** A deep copy (maps, list and the sequence counter). */
    MemoryState copy() {
        MemoryState copy = new MemoryState();
        copy.accounts.putAll(accounts);
        copy.transfersById.putAll(transfersById);
        copy.transferIdByKey.putAll(transferIdByKey);
        copy.ledger.addAll(ledger);
        copy.sequence = sequence;
        return copy;
    }
}
