package com.senior.coinledger.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.InsufficientPointsException;
import com.senior.coinledger.domain.InvalidPointsException;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;

/** Given-when-then tests of the command handler over a fake store: replay, conflict, bounded retry, snapshots. */
class WalletCommandHandlerPlainTest {

    private static final String M1 = "M1";

    private WalletFakeEventStore store;
    private WalletFakeSnapshotStore snapshotStore;
    private EventSerde serde;
    private SnapshotService snapshots;
    private WalletQueryService query;
    private WalletCommandHandler handler;

    @BeforeEach
    void setUp() {
        store = new WalletFakeEventStore();
        wire(store, 5);
    }

    private void wire(WalletFakeEventStore eventStore, int snapshotEvery) {
        store = eventStore;
        snapshotStore = new WalletFakeSnapshotStore();
        serde = new EventSerde();
        query = new WalletQueryService(eventStore, snapshotStore, serde);
        snapshots = new SnapshotService(snapshotStore, query, snapshotEvery);
        handler = new WalletCommandHandler(eventStore, serde, query, snapshots);
    }

    /** A store that, for the first N appends, lets a rival writer win the race first (so the append really conflicts). */
    private static final class ContendedStore extends WalletFakeEventStore {
        private int conflictsLeft;
        private final Deque<NewEvent> rivals = new ArrayDeque<>();
        private int appendCalls;
        private int rivalCounter;
        private boolean hideNextLookup;

        void conflictTimes(int n) {
            conflictsLeft = n;
        }

        void rival(NewEvent event) {
            rivals.add(event);
        }

        /** The next findByCommand answers "nothing" although the event exists: the race between lookup and append. */
        void hideNextLookup() {
            hideNextLookup = true;
        }

        int appendCalls() {
            return appendCalls;
        }

        @Override
        public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
            appendCalls++;
            if (conflictsLeft > 0) {
                conflictsLeft--;
                NewEvent rival = rivals.poll();
                if (rival == null) {
                    rivalCounter++;
                    rival = new EventSerde().toNew(new PointsEarned(1, "RIVAL"),
                            "rival-" + rivalCounter);
                }
                super.append(memberId, currentVersion(memberId), rival);
            }
            return super.append(memberId, expectedVersion, event);
        }

        @Override
        public Optional<StoredEvent> findByCommand(String memberId, String commandId) {
            if (hideNextLookup) {
                hideNextLookup = false;
                return Optional.empty();
            }
            return super.findByCommand(memberId, commandId);
        }
    }

    @Test
    void theStoryEarn100ThenRedeem30() {
        CommandResult first = handler.earn(M1, "c-0001", 100, null, null);
        assertFalse(first.replay());
        assertEquals(1, first.event().version());
        assertEquals("EV-000001", first.event().eventId());
        assertEquals("PointsEarned", first.event().type());
        assertEquals(100L, first.balanceAfter());

        CommandResult second = handler.redeem(M1, "c-0002", 30, null, null);
        assertFalse(second.replay());
        assertEquals(2, second.event().version());
        assertEquals("EV-000002", second.event().eventId());
        assertEquals("PointsRedeemed", second.event().type());
        assertEquals(70L, second.balanceAfter());
        assertEquals(70L, query.currentState(M1).balance());
    }

    @Test
    void anEarnWithoutReasonStoresTheDefaultReasonInSchemaTwo() {
        CommandResult result = handler.earn(M1, "c-1", 10, null, null);
        assertEquals(2, result.event().schemaVersion());
        assertEquals("{\"points\":10,\"reason\":\"UNSPECIFIED\"}", result.event().payload());
        assertEquals("c-1", result.event().commandId());
    }

    @Test
    void aGivenReasonIsStored() {
        CommandResult result = handler.earn(M1, "c-1", 10, "WELCOME", null);
        assertEquals("{\"points\":10,\"reason\":\"WELCOME\"}", result.event().payload());
    }

    @Test
    void theFirstEarnCreatesTheStream() {
        assertEquals(List.of(), store.memberIds());
        handler.earn("M7", "c-1", 5, null, null);
        assertEquals(List.of("M7"), store.memberIds());
        assertEquals(1, store.currentVersion("M7"));
    }

    @Test
    void theSameCommandAgainIsAReplayAndAppendsNothing() {
        CommandResult original = handler.earn(M1, "c-1", 100, null, null);
        CommandResult again = handler.earn(M1, "c-1", 100, null, null);
        assertTrue(again.replay());
        assertEquals(original.event(), again.event());
        assertEquals(original.balanceAfter(), again.balanceAfter());
        assertEquals(1, store.currentVersion(M1));
        assertEquals(1L, store.headPosition());
    }

    @Test
    void aReplayAnswersTheBalanceAtTheOriginalVersionNotTodays() {
        handler.earn(M1, "c-1", 100, null, null);
        handler.earn(M1, "c-2", 50, null, null);
        CommandResult replay = handler.earn(M1, "c-1", 100, null, null);
        assertTrue(replay.replay());
        assertEquals(1, replay.event().version());
        assertEquals(100L, replay.balanceAfter());
        assertEquals(150L, query.currentState(M1).balance());
    }

    @Test
    void aReplayOfARedeemAnswersTheBalanceAtItsVersion() {
        handler.earn(M1, "c-1", 100, null, null);
        handler.redeem(M1, "c-2", 30, null, null);
        handler.earn(M1, "c-3", 1000, null, null);
        CommandResult replay = handler.redeem(M1, "c-2", 30, null, null);
        assertTrue(replay.replay());
        assertEquals(2, replay.event().version());
        assertEquals(70L, replay.balanceAfter());
    }

    @Test
    void theSameCommandIdWithOtherPointsIsACommandConflict() {
        handler.earn(M1, "c-1", 100, null, null);
        CommandConflictException e = assertThrows(CommandConflictException.class,
                () -> handler.earn(M1, "c-1", 101, null, null));
        assertEquals("c-1", e.commandId());
        assertEquals(M1, e.memberId());
        assertEquals(1, store.currentVersion(M1));
    }

    @Test
    void theSameCommandIdForAnotherCommandTypeIsACommandConflict() {
        handler.earn(M1, "c-1", 100, null, null);
        assertThrows(CommandConflictException.class, () -> handler.redeem(M1, "c-1", 100, null, null));
        assertEquals(1, store.currentVersion(M1));
    }

    @Test
    void theSameCommandIdOnAnotherMemberIsAnotherCommand() {
        handler.earn("M1", "c-1", 100, null, null);
        CommandResult other = handler.earn("M2", "c-1", 100, null, null);
        assertFalse(other.replay());
        assertEquals(1, other.event().version());
    }

    @Test
    void aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst() {
        handler.earn(M1, "c-1", 100, null, null);
        handler.earn(M1, "c-2", 5, null, null);
        CommandResult replay = handler.earn(M1, "c-1", 100, null, 0);
        assertTrue(replay.replay());
    }

    @Test
    void aRaceBetweenLookupAndAppendIsAnsweredAsAReplay() {
        ContendedStore racy = new ContendedStore();
        wire(racy, 5);
        CommandResult original = handler.earn(M1, "c-1", 100, null, null);
        racy.hideNextLookup();
        // The lookup misses, the append reports Duplicate (a concurrent request with the same id got there first).
        CommandResult again = handler.earn(M1, "c-1", 100, null, null);
        assertTrue(again.replay());
        assertEquals(original.event(), again.event());
        assertEquals(100L, again.balanceAfter());
        assertEquals(1, racy.currentVersion(M1));
    }

    @Test
    void aRedeemForAMemberWithoutEventsIsNotFoundAndStoresNothing() {
        MemberNotFoundException e = assertThrows(MemberNotFoundException.class,
                () -> handler.redeem("M9", "c-1", 5, null, null));
        assertEquals("M9", e.memberId());
        assertEquals(0L, store.headPosition());
    }

    @Test
    void thePointsRangeIsCheckedBeforeTheMemberLookup() {
        assertThrows(InvalidPointsException.class, () -> handler.redeem("M9", "c-1", 0, null, null));
        assertThrows(InvalidPointsException.class, () -> handler.earn("M9", "c-1", 1_000_001, null, null));
        assertEquals(0L, store.headPosition());
    }

    @Test
    void aRedeemAboveTheBalanceIsRefusedAndStoresNothing() {
        handler.earn(M1, "c-1", 100, null, null);
        InsufficientPointsException e = assertThrows(InsufficientPointsException.class,
                () -> handler.redeem(M1, "c-2", 101, null, null));
        assertEquals(100L, e.balance());
        assertEquals(1, store.currentVersion(M1));
    }

    @Test
    void aRedeemOfTheWholeBalanceLeavesZero() {
        handler.earn(M1, "c-1", 100, null, null);
        CommandResult result = handler.redeem(M1, "c-2", 100, null, null);
        assertEquals(0L, result.balanceAfter());
    }

    @Test
    void aMatchingExpectedVersionIsAccepted() {
        CommandResult first = handler.earn(M1, "c-1", 100, null, 0);
        assertEquals(1, first.event().version());
        CommandResult second = handler.redeem(M1, "c-2", 30, null, 1);
        assertEquals(2, second.event().version());
    }

    @Test
    void aStaleExpectedVersionIsAVersionConflictNamingTheCurrentVersion() {
        handler.earn(M1, "c-1", 100, null, null);
        handler.earn(M1, "c-2", 5, null, null);
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-3", 1, null, 1));
        assertEquals(2, e.currentVersion());
        assertTrue(e.getMessage().contains("2"));
        assertEquals(2, store.currentVersion(M1));
    }

    @Test
    void aFutureExpectedVersionIsAlsoAVersionConflict() {
        handler.earn(M1, "c-1", 100, null, null);
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-2", 1, null, 5));
        assertEquals(1, e.currentVersion());
    }

    @Test
    void anEarnWithAnExpectedVersionOnAnEmptyStreamMustSayZero() {
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-1", 5, null, 3));
        assertEquals(0, e.currentVersion());
    }

    @Test
    void theVersionCheckComesBeforeTheBalanceRule() {
        handler.earn(M1, "c-1", 100, null, null);
        assertThrows(VersionConflictException.class, () -> handler.redeem(M1, "c-2", 999, null, 0));
    }

    @Test
    void theMemberCheckComesBeforeTheVersionCheck() {
        assertThrows(MemberNotFoundException.class, () -> handler.redeem("M9", "c-1", 5, null, 4));
    }

    @Test
    void withoutAnExpectedVersionAConflictIsRetriedAndThenSucceeds() {
        ContendedStore contended = new ContendedStore();
        wire(contended, 0);
        handler.earn(M1, "c-1", 100, null, null);
        contended.conflictTimes(2);
        CommandResult result = handler.earn(M1, "c-2", 10, null, null);
        assertFalse(result.replay());
        // version 1 plus two rival events plus ours
        assertEquals(4, result.event().version());
        assertEquals(112L, result.balanceAfter());
        assertEquals(3, contended.appendCalls() - 1);
    }

    @Test
    void theRetryIsBoundedAtThreeAttemptsInTotal() {
        ContendedStore contended = new ContendedStore();
        wire(contended, 0);
        handler.earn(M1, "c-1", 100, null, null);
        int callsBefore = contended.appendCalls();
        contended.conflictTimes(3);
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-2", 10, null, null));
        assertEquals(3, contended.appendCalls() - callsBefore);
        assertEquals(4, e.currentVersion());
        assertEquals(4, contended.currentVersion(M1));
    }

    @Test
    void aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative() {
        ContendedStore contended = new ContendedStore();
        wire(contended, 0);
        handler.earn(M1, "c-1", 100, null, null);
        contended.conflictTimes(1);
        // The rival redeems 80 first; our redeem of 50 was valid against 100 but is not valid against 20.
        contended.rival(new EventSerde().toNew(new PointsRedeemed(80, "RIVAL"), "rival-x"));
        InsufficientPointsException e = assertThrows(InsufficientPointsException.class,
                () -> handler.redeem(M1, "c-2", 50, null, null));
        assertEquals(20L, e.balance());
        assertEquals(20L, query.currentState(M1).balance());
    }

    @Test
    void withAnExpectedVersionAConflictGoesBackToTheClientWithoutRetry() {
        ContendedStore contended = new ContendedStore();
        wire(contended, 0);
        handler.earn(M1, "c-1", 100, null, null);
        int callsBefore = contended.appendCalls();
        contended.conflictTimes(1);
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-2", 10, null, 1));
        assertEquals(1, contended.appendCalls() - callsBefore);
        assertEquals(2, e.currentVersion());
    }

    @Test
    void aSnapshotIsSavedAtTheConfiguredInterval() {
        for (int i = 1; i <= 4; i++) {
            handler.earn(M1, "c-" + i, 10, null, null);
        }
        assertEquals(Optional.empty(), snapshotStore.find(M1));
        handler.earn(M1, "c-5", 10, null, null);
        assertEquals(Optional.of(new Snapshot(M1, 5, 50)), snapshotStore.find(M1));
        for (int i = 6; i <= 10; i++) {
            handler.earn(M1, "c-" + i, 10, null, null);
        }
        assertEquals(Optional.of(new Snapshot(M1, 10, 100)), snapshotStore.find(M1));
    }

    @Test
    void aReplayDoesNotTakeASnapshot() {
        for (int i = 1; i <= 5; i++) {
            handler.earn(M1, "c-" + i, 10, null, null);
        }
        int saves = snapshotStore.saveCalls;
        handler.earn(M1, "c-5", 10, null, null);
        assertEquals(saves, snapshotStore.saveCalls);
    }

    @Test
    void aFailingSnapshotSaveNeverFailsTheCommand() {
        snapshotStore.failSaves = true;
        CommandResult last = null;
        for (int i = 1; i <= 5; i++) {
            last = handler.earn(M1, "c-" + i, 10, null, null);
        }
        assertEquals(5, last.event().version());
        assertEquals(50L, last.balanceAfter());
        assertEquals(1L, snapshots.failures());
        assertEquals(5, store.currentVersion(M1));
    }

    @Test
    void snapshotsOffMeansNoSnapshotIsEverSaved() {
        wire(new WalletFakeEventStore(), 0);
        for (int i = 1; i <= 10; i++) {
            handler.earn(M1, "c-" + i, 1, null, null);
        }
        assertEquals(0, snapshotStore.saveCalls);
    }

    @Test
    void theHandlerDecidesOnLegacyHistoryThroughTheUpcastChain() {
        store.seedLegacy(M1, "PointsEarned", 50, "legacy-1");
        store.seedLegacy(M1, "PointsRedeemed", 20, "legacy-2");
        CommandResult result = handler.redeem(M1, "c-1", 30, null, null);
        assertEquals(3, result.event().version());
        assertEquals(0L, result.balanceAfter());
        assertThrows(InsufficientPointsException.class, () -> handler.redeem(M1, "c-2", 1, null, null));
    }
}
