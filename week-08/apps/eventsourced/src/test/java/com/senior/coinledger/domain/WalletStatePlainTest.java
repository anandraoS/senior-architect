package com.senior.coinledger.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Plain tests of the aggregate state: folding events, never validating. No Spring, no store. */
class WalletStatePlainTest {

    private static final String M1 = "M1";

    @Test
    void emptyStateHasBalanceZeroAndVersionZero() {
        WalletState state = WalletState.empty(M1);
        assertEquals(M1, state.memberId());
        assertEquals(0L, state.balance());
        assertEquals(0, state.version());
    }

    @Test
    void applyEarnedAddsPointsAndBumpsTheVersion() {
        WalletState next = WalletState.empty(M1).apply(new PointsEarned(100, "BONUS"));
        assertEquals(100L, next.balance());
        assertEquals(1, next.version());
    }

    @Test
    void applyRedeemedSubtractsPointsAndBumpsTheVersion() {
        WalletState next = new WalletState(M1, 100, 1).apply(new PointsRedeemed(30, "GIFT"));
        assertEquals(70L, next.balance());
        assertEquals(2, next.version());
    }

    @Test
    void applyNeverValidatesSoHistoryCanBeReplayedAsItWas() {
        // The rule "balance never below zero" lives in the decision, not in apply: a replay must not refuse a stored fact.
        WalletState next = WalletState.empty(M1).apply(new PointsRedeemed(5, "LEGACY"));
        assertEquals(-5L, next.balance());
        assertEquals(1, next.version());
    }

    @Test
    void applyReturnsANewStateAndLeavesTheOldOneUnchanged() {
        WalletState before = WalletState.empty(M1);
        WalletState after = before.apply(new PointsEarned(1, "X"));
        assertNotSame(before, after);
        assertEquals(0L, before.balance());
        assertEquals(0, before.version());
    }

    @Test
    void rehydrateFromEmptyEqualsApplyingOneByOne() {
        List<WalletEvent> events = List.of(new PointsEarned(100, "A"), new PointsRedeemed(30, "B"),
                new PointsEarned(5, "C"));
        WalletState folded = WalletState.rehydrate(M1, WalletState.empty(M1), events);
        WalletState manual = WalletState.empty(M1).apply(events.get(0)).apply(events.get(1)).apply(events.get(2));
        assertEquals(manual, folded);
        assertEquals(75L, folded.balance());
        assertEquals(3, folded.version());
    }

    @Test
    void rehydrateFromASnapshotStateAddsOnlyTheTail() {
        WalletState snapshotState = new WalletState(M1, 70, 2);
        WalletState result = WalletState.rehydrate(M1, snapshotState, List.of(new PointsEarned(10, "D")));
        assertEquals(80L, result.balance());
        assertEquals(3, result.version());
    }

    @Test
    void rehydrateWithNullStartUsesTheEmptyState() {
        WalletState result = WalletState.rehydrate(M1, null, List.of(new PointsEarned(7, "E")));
        assertEquals(new WalletState(M1, 7, 1), result);
    }

    @Test
    void rehydrateWithNoEventsReturnsTheStartState() {
        WalletState start = new WalletState(M1, 42, 4);
        assertEquals(start, WalletState.rehydrate(M1, start, List.of()));
    }

    @Test
    void rehydrateRefusesAStartStateOfAnotherMember() {
        WalletState other = new WalletState("M2", 1, 1);
        assertThrows(IllegalArgumentException.class, () -> WalletState.rehydrate(M1, other, List.of()));
    }

    @Test
    void theStoryGivesBalance70AtVersion2() {
        WalletState state = WalletState.rehydrate(M1, null,
                List.of(new PointsEarned(100, WalletRules.DEFAULT_REASON), new PointsRedeemed(30, WalletRules.DEFAULT_REASON)));
        assertEquals(70L, state.balance());
        assertEquals(2, state.version());
    }
}
