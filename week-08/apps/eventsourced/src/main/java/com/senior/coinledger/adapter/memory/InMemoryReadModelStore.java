package com.senior.coinledger.adapter.memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;

/**
 * Adapter (in-memory) for the {@link ReadModelStore} port: the query side of CQRS, one wallet row and an ordered list
 * of history rows per member, written only by the projector.
 *
 * <p>{@code append} changes the history and the wallet row under one lock, so a reader never sees a history row
 * without the matching wallet balance. A second row for the same member and version is refused with a
 * {@link StoreException} (the in-memory twin of the primary key {@code (member_id, version)}): the projector's
 * idempotence is checked in its own code, this is the last line of defence.
 *
 * <p>Constructor shape: {@code new InMemoryReadModelStore()}.
 */
public final class InMemoryReadModelStore implements ReadModelStore {

    private final Object lock = new Object();
    private final Map<String, WalletView> wallets = new HashMap<>();
    private final Map<String, TreeMap<Integer, HistoryEntry>> histories = new HashMap<>();

    @Override
    public Optional<WalletView> wallet(String memberId) {
        synchronized (lock) {
            return Optional.ofNullable(wallets.get(memberId));
        }
    }

    @Override
    public List<HistoryEntry> history(String memberId) {
        synchronized (lock) {
            TreeMap<Integer, HistoryEntry> rows = histories.get(memberId);
            return rows == null ? List.of() : List.copyOf(new ArrayList<>(rows.values()));
        }
    }

    @Override
    public int lastVersion(String memberId) {
        synchronized (lock) {
            WalletView view = wallets.get(memberId);
            return view == null ? 0 : view.lastVersion();
        }
    }

    @Override
    public void append(String memberId, HistoryEntry entry) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(entry, "entry");
        synchronized (lock) {
            TreeMap<Integer, HistoryEntry> rows = histories.computeIfAbsent(memberId, key -> new TreeMap<>());
            if (rows.containsKey(entry.version())) {
                throw new StoreException("history row already exists for " + memberId + " version " + entry.version());
            }
            rows.put(entry.version(), entry);
            wallets.put(memberId, new WalletView(memberId, entry.balanceAfter(), entry.version()));
        }
    }

    @Override
    public void clear() {
        synchronized (lock) {
            wallets.clear();
            histories.clear();
        }
    }

    @Override
    public boolean corrupt(String memberId, long balance) {
        synchronized (lock) {
            WalletView view = wallets.get(memberId);
            if (view == null) {
                return false;
            }
            // Only the balance changes: the history rows stay as they are, which is what reconciliation will notice.
            wallets.put(memberId, new WalletView(memberId, balance, view.lastVersion()));
            return true;
        }
    }

    @Override
    public void reset() {
        clear();
    }
}
