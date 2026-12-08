package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Test-local fake of the {@link ReadModelStore} port. Like the real stores it refuses a second history row
 * for the same (member, version) with a StoreException instead of overwriting it.
 */
public final class FakeReadModelStore implements ReadModelStore {

    private final Map<String, WalletView> wallets = new HashMap<>();
    private final Map<String, List<HistoryEntry>> histories = new HashMap<>();
    private int appendCalls;

    @Override
    public synchronized Optional<WalletView> wallet(String memberId) {
        return Optional.ofNullable(wallets.get(memberId));
    }

    @Override
    public synchronized List<HistoryEntry> history(String memberId) {
        List<HistoryEntry> rows = new ArrayList<>(histories.getOrDefault(memberId, List.of()));
        rows.sort((a, b) -> Integer.compare(a.version(), b.version()));
        return rows;
    }

    @Override
    public synchronized int lastVersion(String memberId) {
        WalletView view = wallets.get(memberId);
        return view == null ? 0 : view.lastVersion();
    }

    @Override
    public synchronized void append(String memberId, HistoryEntry entry) {
        appendCalls++;
        List<HistoryEntry> rows = histories.computeIfAbsent(memberId, k -> new ArrayList<>());
        for (HistoryEntry existing : rows) {
            if (existing.version() == entry.version()) {
                throw new StoreException("history row already exists");
            }
        }
        rows.add(entry);
        wallets.put(memberId, new WalletView(memberId, entry.balanceAfter(), entry.version()));
    }

    @Override
    public synchronized void clear() {
        wallets.clear();
        histories.clear();
    }

    @Override
    public synchronized boolean corrupt(String memberId, long balance) {
        WalletView view = wallets.get(memberId);
        if (view == null) {
            return false;
        }
        wallets.put(memberId, new WalletView(memberId, balance, view.lastVersion()));
        return true;
    }

    @Override
    public synchronized void reset() {
        clear();
        appendCalls = 0;
    }

    /** Number of append calls received (also the refused ones). */
    public synchronized int appendCalls() {
        return appendCalls;
    }
}
