package com.senior.coinledger.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.domain.WalletState;

/** Plain tests of the snapshot policy: interval, swallowed failures, explicit take from a full replay. */
class SnapshotServicePlainTest {

    private static final String M1 = "M1";

    private WalletFakeEventStore events;
    private WalletFakeSnapshotStore store;
    private WalletQueryService query;

    @BeforeEach
    void setUp() {
        events = new WalletFakeEventStore();
        store = new WalletFakeSnapshotStore();
        query = new WalletQueryService(events, store, new EventSerde());
    }

    private SnapshotService service(int every) {
        return new SnapshotService(store, query, every);
    }

    @Test
    void aSnapshotIsSavedOnlyWhenTheVersionIsAMultipleOfTheInterval() {
        SnapshotService service = service(5);
        service.maybeSnapshot(new WalletState(M1, 40, 4));
        assertEquals(Optional.empty(), store.find(M1));
        service.maybeSnapshot(new WalletState(M1, 50, 5));
        assertEquals(Optional.of(new Snapshot(M1, 5, 50)), store.find(M1));
        service.maybeSnapshot(new WalletState(M1, 60, 6));
        assertEquals(Optional.of(new Snapshot(M1, 5, 50)), store.find(M1));
        service.maybeSnapshot(new WalletState(M1, 100, 10));
        assertEquals(Optional.of(new Snapshot(M1, 10, 100)), store.find(M1));
    }

    @Test
    void anIntervalOfOneSnapshotsEveryEvent() {
        SnapshotService service = service(1);
        service.maybeSnapshot(new WalletState(M1, 7, 1));
        assertEquals(Optional.of(new Snapshot(M1, 1, 7)), store.find(M1));
    }

    @Test
    void anIntervalOfZeroTurnsSnapshotsOff() {
        SnapshotService service = service(0);
        service.maybeSnapshot(new WalletState(M1, 50, 5));
        service.maybeSnapshot(new WalletState(M1, 100, 10));
        assertEquals(0, store.saveCalls);
        assertEquals(0, service.snapshotEvery());
    }

    @Test
    void versionZeroIsNeverSnapshotted() {
        service(5).maybeSnapshot(WalletState.empty(M1));
        assertEquals(0, store.saveCalls);
    }

    @Test
    void theIntervalIsExposedForTheLabInfo() {
        assertEquals(5, service(5).snapshotEvery());
    }

    @Test
    void aFailingSaveIsSwallowedAndCounted() {
        SnapshotService service = service(5);
        store.failSaves = true;
        service.maybeSnapshot(new WalletState(M1, 50, 5));
        service.maybeSnapshot(new WalletState(M1, 100, 10));
        assertEquals(2L, service.failures());
        assertEquals(Optional.empty(), store.find(M1));
    }

    @Test
    void anyRuntimeFailureOfTheStoreIsSwallowed() {
        SnapshotStore exploding = new SnapshotStore() {
            @Override
            public Optional<Snapshot> find(String memberId) {
                return Optional.empty();
            }

            @Override
            public void save(Snapshot snapshot) {
                throw new IllegalStateException("boom");
            }

            @Override
            public int deleteOne(String memberId) {
                return 0;
            }

            @Override
            public int deleteAll() {
                return 0;
            }

            @Override
            public void reset() {
            }
        };
        SnapshotService service = new SnapshotService(exploding, query, 1);
        service.maybeSnapshot(new WalletState(M1, 1, 1));
        assertEquals(1L, service.failures());
    }

    @Test
    void resetCountersClearsTheFailureCounter() {
        SnapshotService service = service(1);
        store.failSaves = true;
        service.maybeSnapshot(new WalletState(M1, 1, 1));
        assertEquals(1L, service.failures());
        service.resetCounters();
        assertEquals(0L, service.failures());
    }

    @Test
    void takeSavesTheSnapshotOfTheFullReplayAtTheCurrentVersion() {
        events.seedEarned(M1, 100, "c-1");
        events.seedRedeemed(M1, 30, "c-2");
        events.seedEarned(M1, 5, "c-3");
        Snapshot taken = service(5).take(M1);
        assertEquals(new Snapshot(M1, 3, 75), taken);
        assertEquals(Optional.of(taken), store.find(M1));
    }

    @Test
    void takeWorksEvenWhenTheIntervalIsOff() {
        events.seedEarned(M1, 10, "c-1");
        assertEquals(new Snapshot(M1, 1, 10), service(0).take(M1));
    }

    @Test
    void takeIgnoresAndReplacesACorruptedSnapshot() {
        events.seedEarned(M1, 100, "c-1");
        events.seedEarned(M1, 20, "c-2");
        store.save(new Snapshot(M1, 2, 999999));
        Snapshot taken = service(5).take(M1);
        assertEquals(new Snapshot(M1, 2, 120), taken);
        assertEquals(Optional.of(new Snapshot(M1, 2, 120)), store.find(M1));
    }

    @Test
    void takeForAMemberWithoutEventsIsNotFound() {
        MemberNotFoundException e = assertThrows(MemberNotFoundException.class, () -> service(5).take("M9"));
        assertEquals("M9", e.memberId());
        assertEquals(0, store.saveCalls);
    }

    @Test
    void aFailureOfAnExplicitTakeIsNotSwallowed() {
        events.seedEarned(M1, 10, "c-1");
        store.failSaves = true;
        assertThrows(StoreException.class, () -> service(5).take(M1));
    }

    @Test
    void takeDoesNotCountAsAnAutomaticFailure() {
        events.seedEarned(M1, 10, "c-1");
        SnapshotService service = service(5);
        store.failSaves = true;
        assertThrows(StoreException.class, () -> service.take(M1));
        assertEquals(0L, service.failures());
    }
}
