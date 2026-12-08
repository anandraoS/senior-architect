package com.senior.coinledger.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.WalletState;

/** Plain tests of the state rebuild: snapshot plus tail equals full replay, bad snapshots are ignored, time travel. */
class WalletQueryServicePlainTest {

    private static final String M1 = "M1";

    /** Records the afterVersion of every loadStream call and can hide the first event of a tail (a corrupt stream). */
    private static final class SpyStore extends WalletFakeEventStore {
        final List<Integer> loadedAfter = new ArrayList<>();
        boolean dropFirstOfTail;

        @Override
        public List<StoredEvent> loadStream(String memberId, int afterVersion) {
            loadedAfter.add(afterVersion);
            List<StoredEvent> all = super.loadStream(memberId, afterVersion);
            if (dropFirstOfTail && !all.isEmpty()) {
                return new ArrayList<>(all.subList(1, all.size()));
            }
            return all;
        }
    }

    private SpyStore store;
    private WalletFakeSnapshotStore snapshotStore;
    private WalletQueryService query;

    @BeforeEach
    void setUp() {
        store = new SpyStore();
        snapshotStore = new WalletFakeSnapshotStore();
        query = new WalletQueryService(store, snapshotStore, new EventSerde());
    }

    /** Earns 10, 20, 30, 40, 50 (balances 10, 30, 60, 100, 150). */
    private void seedFive() {
        for (int i = 1; i <= 5; i++) {
            store.seedEarned(M1, i * 10L, "c-" + i);
        }
    }

    @Test
    void aMemberWithoutEventsHasTheEmptyStateAndDoesNotExist() {
        assertEquals(WalletState.empty("M4"), query.currentState("M4"));
        assertFalse(query.exists("M4"));
    }

    @Test
    void aMemberWithEventsExistsAndReplaysToTheBalance() {
        store.seedEarned(M1, 100, "c-1");
        store.seedRedeemed(M1, 30, "c-2");
        assertTrue(query.exists(M1));
        assertEquals(new WalletState(M1, 70, 2), query.currentState(M1));
    }

    @Test
    void withoutASnapshotTheWholeStreamIsReplayed() {
        seedFive();
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        assertEquals(List.of(0), store.loadedAfter);
    }

    @Test
    void snapshotPlusTailEqualsTheFullReplay() {
        seedFive();
        WalletState full = query.fullReplay(M1);
        snapshotStore.save(new Snapshot(M1, 3, 60));
        store.loadedAfter.clear();
        WalletState viaSnapshot = query.currentState(M1);
        assertEquals(full, viaSnapshot);
        assertEquals(List.of(3), store.loadedAfter);
    }

    @Test
    void aSnapshotAtTheHeadNeedsNoTailEvents() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 5, 150));
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        assertEquals(List.of(5), store.loadedAfter);
    }

    @Test
    void aSnapshotAboveTheHeadIsIgnored() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 9, 99999));
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        assertEquals(List.of(0), store.loadedAfter);
    }

    @Test
    void aSnapshotWithAVersionBelowOneIsIgnored() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 0, 99999));
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        snapshotStore.save(new Snapshot(M1, -2, 99999));
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
    }

    @Test
    void aSnapshotThatCannotBeReadFallsBackToTheFullReplay() {
        seedFive();
        snapshotStore.failFinds = true;
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        assertEquals(new WalletState(M1, 60, 3), query.stateAsOf(M1, 3));
    }

    @Test
    void aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay() {
        // The version check cannot see a wrong balance: that is what reconciliation is for. A snapshot is a cache.
        seedFive();
        snapshotStore.save(new Snapshot(M1, 4, 999));
        assertEquals(new WalletState(M1, 1049, 5), query.currentState(M1));
        assertEquals(new WalletState(M1, 150, 5), query.fullReplay(M1));
    }

    @Test
    void stateAsOfZeroIsEmptyForAnExistingMember() {
        seedFive();
        assertEquals(new WalletState(M1, 0, 0), query.stateAsOf(M1, 0));
    }

    @Test
    void stateAsOfEachVersionIsTheFoldOfThoseEvents() {
        seedFive();
        assertEquals(new WalletState(M1, 10, 1), query.stateAsOf(M1, 1));
        assertEquals(new WalletState(M1, 30, 2), query.stateAsOf(M1, 2));
        assertEquals(new WalletState(M1, 60, 3), query.stateAsOf(M1, 3));
        assertEquals(new WalletState(M1, 100, 4), query.stateAsOf(M1, 4));
        assertEquals(new WalletState(M1, 150, 5), query.stateAsOf(M1, 5));
    }

    @Test
    void stateAsOfAboveTheHeadAnswersTheHeadSoTheCallerCanSeeTheGap() {
        seedFive();
        WalletState state = query.stateAsOf(M1, 9);
        assertEquals(5, state.version());
        assertEquals(150L, state.balance());
    }

    @Test
    void stateAsOfForAnUnknownMemberIsEmpty() {
        assertEquals(WalletState.empty("M4"), query.stateAsOf("M4", 3));
    }

    @Test
    void stateAsOfRefusesANegativeVersion() {
        assertThrows(IllegalArgumentException.class, () -> query.stateAsOf(M1, -1));
    }

    @Test
    void stateAsOfIgnoresASnapshotAboveTheRequestedVersion() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 4, 999));
        store.loadedAfter.clear();
        assertEquals(new WalletState(M1, 60, 3), query.stateAsOf(M1, 3));
        assertEquals(List.of(0), store.loadedAfter);
    }

    @Test
    void stateAsOfUsesASnapshotAtOrBelowTheRequestedVersion() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 4, 100));
        store.loadedAfter.clear();
        assertEquals(new WalletState(M1, 150, 5), query.stateAsOf(M1, 5));
        assertEquals(List.of(4), store.loadedAfter);
        store.loadedAfter.clear();
        assertEquals(new WalletState(M1, 100, 4), query.stateAsOf(M1, 4));
        assertEquals(List.of(4), store.loadedAfter);
    }

    @Test
    void stateAsOfStopsAtTheRequestedVersionEvenWhenTheTailIsLonger() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 1, 10));
        assertEquals(new WalletState(M1, 60, 3), query.stateAsOf(M1, 3));
    }

    @Test
    void legacyEventsAreUpcastDuringTheReplay() {
        store.seedEarned(M1, 100, "c-1");
        store.seedLegacy(M1, "PointsEarned", 50, "legacy-2");
        store.seedLegacy(M1, "PointsRedeemed", 20, "legacy-3");
        assertEquals(new WalletState(M1, 130, 3), query.currentState(M1));
        assertEquals(new WalletState(M1, 150, 2), query.stateAsOf(M1, 2));
    }

    @Test
    void fullReplayIgnoresAnyAndEverySnapshot() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 5, 1));
        store.loadedAfter.clear();
        assertEquals(new WalletState(M1, 150, 5), query.fullReplay(M1));
        assertEquals(List.of(0), store.loadedAfter);
    }

    @Test
    void aStreamWithAGapIsAStoreFailureNotASilentWrongBalance() {
        seedFive();
        store.dropFirstOfTail = true;
        assertThrows(StoreException.class, () -> query.currentState(M1));
    }

    @Test
    void anUnreadableEventFailsTheRebuildLoudly() {
        store.seedEarned(M1, 100, "c-1");
        store.seedLegacy(M1, "PointsEarned", 5, "legacy-2");
        // Hand-written bad row: schema 7 does not exist.
        store.append(M1, store.currentVersion(M1), new NewEvent("PointsEarned", 7, "{}", "c-bad"));
        assertThrows(UnknownEventException.class, () -> query.currentState(M1));
    }
}
