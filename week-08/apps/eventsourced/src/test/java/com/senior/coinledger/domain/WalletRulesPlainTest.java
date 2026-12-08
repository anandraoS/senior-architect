package com.senior.coinledger.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Plain tests of the business rules (given a state, when a decision is taken, then an event or an exception). */
class WalletRulesPlainTest {

    private static final WalletState EMPTY = WalletState.empty("M1");
    private static final WalletState HOLDS_100 = new WalletState("M1", 100, 1);

    @Test
    void constantsMatchTheContract() {
        assertEquals(1L, WalletRules.MIN_POINTS);
        assertEquals(1_000_000L, WalletRules.MAX_POINTS);
        assertEquals("UNSPECIFIED", WalletRules.DEFAULT_REASON);
        assertEquals("LEGACY", WalletRules.LEGACY_REASON);
    }

    @Test
    void earnDecidesAPointsEarnedEvent() {
        assertEquals(new PointsEarned(100, "BONUS"), WalletRules.decideEarn(EMPTY, 100, "BONUS"));
    }

    @Test
    void earnWithoutReasonUsesTheDefault() {
        assertEquals(new PointsEarned(5, "UNSPECIFIED"), WalletRules.decideEarn(EMPTY, 5, null));
    }

    @Test
    void earnAcceptsBothBoundaries() {
        assertEquals(1L, WalletRules.decideEarn(EMPTY, 1, null).points());
        assertEquals(1_000_000L, WalletRules.decideEarn(EMPTY, 1_000_000, null).points());
    }

    @Test
    void earnRejectsZeroNegativeAndTooManyPoints() {
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideEarn(EMPTY, 0, null));
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideEarn(EMPTY, -3, null));
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideEarn(EMPTY, 1_000_001, null));
    }

    @Test
    void invalidPointsExceptionKeepsTheRejectedValue() {
        InvalidPointsException e = assertThrows(InvalidPointsException.class, () -> WalletRules.decideEarn(EMPTY, 0, null));
        assertEquals(0L, e.points());
        assertTrue(e instanceof DomainException);
    }

    @Test
    void redeemDecidesAPointsRedeemedEvent() {
        assertEquals(new PointsRedeemed(30, "GIFT"), WalletRules.decideRedeem(HOLDS_100, 30, "GIFT"));
    }

    @Test
    void redeemOfTheWholeBalanceIsAllowed() {
        assertEquals(new PointsRedeemed(100, "UNSPECIFIED"), WalletRules.decideRedeem(HOLDS_100, 100, null));
    }

    @Test
    void redeemOfOnePointTooManyIsInsufficient() {
        InsufficientPointsException e = assertThrows(InsufficientPointsException.class,
                () -> WalletRules.decideRedeem(HOLDS_100, 101, null));
        assertEquals(100L, e.balance());
        assertEquals(101L, e.requested());
        assertTrue(e instanceof DomainException);
    }

    @Test
    void redeemFromAnEmptyWalletIsInsufficient() {
        assertThrows(InsufficientPointsException.class, () -> WalletRules.decideRedeem(EMPTY, 1, null));
    }

    @Test
    void redeemChecksTheRangeBeforeTheBalance() {
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideRedeem(EMPTY, 0, null));
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideRedeem(HOLDS_100, 1_000_001, null));
    }

    @Test
    void aReasonThatBreaksTheFormatIsAProgrammingError() {
        assertThrows(IllegalArgumentException.class, () -> WalletRules.decideEarn(EMPTY, 1, "bad;reason"));
        assertThrows(IllegalArgumentException.class, () -> WalletRules.decideRedeem(HOLDS_100, 1, ""));
    }

    @Test
    void requirePointsInRangeAcceptsTheRangeOnly() {
        WalletRules.requirePointsInRange(1);
        WalletRules.requirePointsInRange(1_000_000);
        assertThrows(InvalidPointsException.class, () -> WalletRules.requirePointsInRange(0));
        assertThrows(InvalidPointsException.class, () -> WalletRules.requirePointsInRange(1_000_001));
    }

    @Test
    void memberIdFormat() {
        assertTrue(WalletRules.validMemberId("M1"));
        assertTrue(WalletRules.validMemberId("M123456"));
        assertFalse(WalletRules.validMemberId("M1234567"));
        assertFalse(WalletRules.validMemberId("M"));
        assertFalse(WalletRules.validMemberId("m1"));
        assertFalse(WalletRules.validMemberId("X1"));
        assertFalse(WalletRules.validMemberId("M1a"));
        assertFalse(WalletRules.validMemberId("M1\n"));
        assertFalse(WalletRules.validMemberId(" M1"));
        assertFalse(WalletRules.validMemberId(""));
        assertFalse(WalletRules.validMemberId(null));
    }

    @Test
    void reasonFormat() {
        assertTrue(WalletRules.validReason("BONUS"));
        assertTrue(WalletRules.validReason("a b_c.d-e 1"));
        assertTrue(WalletRules.validReason("x".repeat(40)));
        assertFalse(WalletRules.validReason("x".repeat(41)));
        assertFalse(WalletRules.validReason(""));
        assertFalse(WalletRules.validReason("semi;colon"));
        assertFalse(WalletRules.validReason("quote\""));
        assertFalse(WalletRules.validReason("line\nbreak"));
        assertFalse(WalletRules.validReason(null));
    }

    @Test
    void commandIdFormat() {
        assertTrue(WalletRules.validCommandId("c-0001"));
        assertTrue(WalletRules.validCommandId("A_b-9"));
        assertTrue(WalletRules.validCommandId("x".repeat(64)));
        assertFalse(WalletRules.validCommandId("x".repeat(65)));
        assertFalse(WalletRules.validCommandId(""));
        assertFalse(WalletRules.validCommandId("has space"));
        assertFalse(WalletRules.validCommandId("dot.not.allowed"));
        assertFalse(WalletRules.validCommandId("c-1\n"));
        assertFalse(WalletRules.validCommandId(null));
    }
}
