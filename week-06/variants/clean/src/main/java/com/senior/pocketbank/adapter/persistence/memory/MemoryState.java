package com.senior.pocketbank.adapter.persistence.memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.Fixture;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;

/**
 * Interface adapter (memory persistence): ALL mutable state of the in-memory bank in one object, so that a snapshot is one
 * call and a rollback is one reference swap. Not thread safe by itself: {@link MemoryStore} only hands it out under its
 * global lock.
 *
 * <p>The entities inside are immutable records, so copying the containers is a deep copy of everything mutable.
 */
final class MemoryState {

    /** Accounts by id; the natural String order is the ascending id order the contract needs. */
    final TreeMap<String, Account> accounts = new TreeMap<>();

    /** Transfers by id, in the order they were stored. */
    final LinkedHashMap<String, TransferRecord> transfersById = new LinkedHashMap<>();

    /** The same transfers by idempotency key. */
    final HashMap<String, TransferRecord> transfersByKey = new HashMap<>();

    /** All ledger lines in the order they were written. */
    final ArrayList<LedgerEntry> ledger = new ArrayList<>();

    /** The last transfer sequence number issued; part of the snapshot, so a rolled-back id is issued again. */
    long sequence;

    /** The opening state: the fixture accounts, nothing else, sequence at 0 (the next id is TRF-000001). */
    static MemoryState fixture() {
        MemoryState state = new MemoryState();
        for (Account account : Fixture.accounts()) {
            state.accounts.put(account.id(), account);
        }
        return state;
    }

    /** A deep copy: new containers holding the same immutable entities. */
    MemoryState copy() {
        MemoryState copy = new MemoryState();
        copy.accounts.putAll(accounts);
        for (Map.Entry<String, TransferRecord> entry : transfersById.entrySet()) {
            copy.transfersById.put(entry.getKey(), entry.getValue());
        }
        copy.transfersByKey.putAll(transfersByKey);
        copy.ledger.addAll(ledger);
        copy.sequence = sequence;
        return copy;
    }
}
