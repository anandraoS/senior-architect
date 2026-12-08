package com.senior.coinledger.adapter.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;

/** Plain test of the in-memory read model store: atomic append, refusal of a duplicate row, corrupt, clear, reset. */
class InMemoryReadModelStorePlainTest {

    private InMemoryReadModelStore store;

    @BeforeEach
    void create() {
        store = new InMemoryReadModelStore();
    }

    private static HistoryEntry entry(int version, String type, long points, long balanceAfter) {
        return new HistoryEntry(version, String.format("EV-%06d", version), type, points, "UNSPECIFIED",
                "2026-01-01T00:00:00Z", balanceAfter);
    }

    @Test
    void appendWritesTheHistoryRowAndMovesTheWalletRowTogether() {
        assertTrue(store.wallet("M1").isEmpty());
        assertEquals(0, store.lastVersion("M1"));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertEquals(new WalletView("M1", 100, 1), store.wallet("M1").orElseThrow());
        store.append("M1", entry(2, "PointsRedeemed", 30, 70));
        assertEquals(new WalletView("M1", 70, 2), store.wallet("M1").orElseThrow());
        assertEquals(2, store.lastVersion("M1"));
        assertEquals(2, store.history("M1").size());
    }

    @Test
    void historyIsOrderedByVersionWhateverTheInsertionOrder() {
        store.append("M1", entry(2, "PointsRedeemed", 30, 70));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        List<HistoryEntry> history = store.history("M1");
        assertEquals(1, history.get(0).version());
        assertEquals(2, history.get(1).version());
    }

    @Test
    void aSecondRowForTheSameMemberAndVersionIsRefusedAndNothingChanges() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertThrows(StoreException.class, () -> store.append("M1", entry(1, "PointsEarned", 5, 5)));
        assertEquals(new WalletView("M1", 100, 1), store.wallet("M1").orElseThrow());
        assertEquals(1, store.history("M1").size());
        assertEquals(100L, store.history("M1").get(0).points());
    }

    @Test
    void membersAreIndependent() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.append("M2", entry(1, "PointsEarned", 7, 7));
        assertEquals(100L, store.wallet("M1").orElseThrow().balance());
        assertEquals(7L, store.wallet("M2").orElseThrow().balance());
        assertTrue(store.history("M3").isEmpty());
    }

    @Test
    void corruptChangesOnlyTheWalletBalanceAndReportsWhetherTheRowExists() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertTrue(store.corrupt("M1", 999));
        WalletView view = store.wallet("M1").orElseThrow();
        assertEquals(999L, view.balance());
        assertEquals(1, view.lastVersion());
        assertEquals(100L, store.history("M1").get(0).balanceAfter());
        assertFalse(store.corrupt("M9", 5));
        assertTrue(store.wallet("M9").isEmpty());
    }

    @Test
    void clearEmptiesWalletsAndHistoriesAndAllowsTheSameVersionAgain() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.clear();
        assertTrue(store.wallet("M1").isEmpty());
        assertTrue(store.history("M1").isEmpty());
        assertEquals(0, store.lastVersion("M1"));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertEquals(1, store.history("M1").size());
    }

    @Test
    void resetEmptiesEverything() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.append("M2", entry(1, "PointsEarned", 3, 3));
        store.reset();
        assertTrue(store.wallet("M1").isEmpty());
        assertTrue(store.wallet("M2").isEmpty());
        assertTrue(store.history("M1").isEmpty());
    }
}
