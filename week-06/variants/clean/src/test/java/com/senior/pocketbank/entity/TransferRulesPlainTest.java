package com.senior.pocketbank.entity;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Plain test of the transfer rules in the entity ring: amount range, distinct accounts, key format, funds. No Spring. */
class TransferRulesPlainTest {

    private static final Account ASHA = new Account("ACC-A", "Asha Rao", 100_000L, 100_000L);
    private static final Account BALA = new Account("ACC-B", "Bala Iyer", 100_000L, 100_000L);

    @Test
    void amountBoundsAreInclusive() {
        assertDoesNotThrow(() -> TransferRules.checkAmount(1L));
        assertDoesNotThrow(() -> TransferRules.checkAmount(100_000_000L));
    }

    @Test
    void amountBelowTheMinimumIsInvalid() {
        for (long amount : new long[] {0L, -1L, Long.MIN_VALUE}) {
            assertThrows(InvalidAmountException.class, () -> TransferRules.checkAmount(amount), "amount " + amount);
        }
    }

    @Test
    void amountAboveTheMaximumIsInvalid() {
        assertThrows(InvalidAmountException.class, () -> TransferRules.checkAmount(100_000_001L));
        assertThrows(InvalidAmountException.class, () -> TransferRules.checkAmount(Long.MAX_VALUE));
    }

    @Test
    void sameAccountIsRefusedAndDifferentAccountsPass() {
        assertThrows(SameAccountException.class, () -> TransferRules.checkDistinct("ACC-A", "ACC-A"));
        assertDoesNotThrow(() -> TransferRules.checkDistinct("ACC-A", "ACC-B"));
    }

    @Test
    void idempotencyKeyOfEightToSixtyFourAllowedCharactersIsValid() {
        for (String key : new String[] {"exactly8", "k".repeat(64), "A.b_c-1x", "contract-key-0001"}) {
            assertDoesNotThrow(() -> TransferRules.checkIdempotencyKey(key), key);
        }
    }

    @Test
    void idempotencyKeyOfTheWrongLengthOrWithIllegalCharactersIsInvalid() {
        for (String key : new String[] {"short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1", "", "ünïcode-key-1"}) {
            assertThrows(InvalidIdempotencyKeyException.class, () -> TransferRules.checkIdempotencyKey(key), "key '" + key + "'");
        }
        assertThrows(InvalidIdempotencyKeyException.class, () -> TransferRules.checkIdempotencyKey(null));
    }

    @Test
    void planMovesTheAmountFromSourceToDestination() {
        TransferRules.Plan plan = TransferRules.plan(ASHA, BALA, 10_000L);
        assertEquals(90_000L, plan.from().balanceMinor());
        assertEquals(110_000L, plan.to().balanceMinor());
    }

    @Test
    void planConservesTheTotal() {
        TransferRules.Plan plan = TransferRules.plan(ASHA, BALA, 12_345L);
        assertEquals(ASHA.balanceMinor() + BALA.balanceMinor(), plan.from().balanceMinor() + plan.to().balanceMinor());
    }

    @Test
    void planAllowsExactlyTheBalanceAndRefusesOneMore() {
        TransferRules.Plan all = TransferRules.plan(ASHA, BALA, 100_000L);
        assertEquals(0L, all.from().balanceMinor());
        assertEquals(200_000L, all.to().balanceMinor());
        assertThrows(InsufficientFundsException.class, () -> TransferRules.plan(ASHA, BALA, 100_001L));
    }

    @Test
    void planDoesNotChangeItsInputs() {
        TransferRules.plan(ASHA, BALA, 10_000L);
        assertEquals(100_000L, ASHA.balanceMinor());
        assertEquals(100_000L, BALA.balanceMinor());
    }
}
