package com.senior.pocketbank.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the domain policy (no Spring, no fakes needed: the rules are static and pure). It is the cheapest
 * kind of test of the hexagonal variant, and the reason the domain has no framework import. GENERATED / NOT EXECUTED.
 */
class TransferPolicyPlainTest {

    @Test
    void amountBoundsAreInclusive() {
        TransferPolicy.requireAmountInRange(1L);
        TransferPolicy.requireAmountInRange(100_000_000L);
        for (long bad : new long[] {0L, -1L, 100_000_001L, Long.MIN_VALUE, Long.MAX_VALUE}) {
            assertThrows(DomainException.InvalidAmount.class, () -> TransferPolicy.requireAmountInRange(bad), "amount " + bad);
        }
    }

    @Test
    void sameAccountIsRefused() {
        TransferPolicy.requireDistinctAccounts("ACC-A", "ACC-B");
        assertThrows(DomainException.SameAccount.class, () -> TransferPolicy.requireDistinctAccounts("ACC-A", "ACC-A"));
    }

    @Test
    void accountIdFormat() {
        assertTrue(TransferPolicy.isValidAccountId("ACC-A"));
        assertTrue(TransferPolicy.isValidAccountId("a"));
        assertTrue(TransferPolicy.isValidAccountId("A".repeat(32)));
        assertFalse(TransferPolicy.isValidAccountId("A".repeat(33)));
        assertFalse(TransferPolicy.isValidAccountId(""));
        assertFalse(TransferPolicy.isValidAccountId("bad_id"));
        assertFalse(TransferPolicy.isValidAccountId("ACC A"));
        assertFalse(TransferPolicy.isValidAccountId("ACC-A\n"));
        assertFalse(TransferPolicy.isValidAccountId(null));
        assertThrows(DomainException.InvalidAccountId.class, () -> TransferPolicy.requireValidAccountId("bad_id"));
    }

    @Test
    void transferIdFormat() {
        assertEquals("TRF-000001", TransferPolicy.formatTransferId(1));
        assertEquals("TRF-000042", TransferPolicy.formatTransferId(42));
        assertEquals("TRF-999999", TransferPolicy.formatTransferId(999_999));
        assertTrue(TransferPolicy.isValidTransferId("TRF-000001"));
        for (String bad : new String[] {"abc", "TRF-12345", "TRF-1234567", "trf-000001", "TRF-00000a", "", null}) {
            assertFalse(TransferPolicy.isValidTransferId(bad), "id " + bad);
        }
    }

    @Test
    void idempotencyKeyIsRequiredThenValidated() {
        assertThrows(DomainException.IdempotencyKeyRequired.class, () -> TransferPolicy.requireIdempotencyKey(null));
        TransferPolicy.requireIdempotencyKey("exactly8");
        TransferPolicy.requireIdempotencyKey("k".repeat(64));
        TransferPolicy.requireIdempotencyKey("A.b_c-1234");
        for (String bad : new String[] {"short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1", ""}) {
            assertThrows(DomainException.InvalidIdempotencyKey.class, () -> TransferPolicy.requireIdempotencyKey(bad),
                    "key '" + bad + "'");
        }
    }

    @Test
    void transferOfExactlyTheBalanceIsAllowedOneMoreIsNot() {
        Account account = new Account("ACC-A", "Asha Rao", 5_000L, 5_000L);
        TransferPolicy.requireFunds(account, 5_000L);
        assertThrows(DomainException.InsufficientFunds.class, () -> TransferPolicy.requireFunds(account, 5_001L));
    }

    @Test
    void debitAndCreditProduceNewValuesAndLeaveTheInputsAlone() {
        Account from = new Account("ACC-A", "Asha Rao", 100_000L, 100_000L);
        Account to = new Account("ACC-B", "Bala Iyer", 100_000L, 100_000L);
        Account debited = TransferPolicy.debit(from, 10_000L);
        Account credited = TransferPolicy.credit(to, 10_000L);
        assertEquals(90_000L, debited.balanceMinor());
        assertEquals(110_000L, credited.balanceMinor());
        assertEquals(100_000L, from.balanceMinor(), "records are immutable");
        assertEquals(100_000L, debited.openingMinor(), "the opening balance never changes");
        assertEquals("Asha Rao", debited.holder());
    }

    @Test
    void requestHashIsStableHexAndSensitiveToEveryPart() {
        String hash = TransferPolicy.requestHash("ACC-A", "ACC-B", 10_000L);
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"), "lower-case hex: " + hash);
        assertEquals(hash, TransferPolicy.requestHash("ACC-A", "ACC-B", 10_000L));
        assertNotEquals(hash, TransferPolicy.requestHash("ACC-A", "ACC-B", 10_001L));
        assertNotEquals(hash, TransferPolicy.requestHash("ACC-B", "ACC-A", 10_000L));
        assertNotEquals(hash, TransferPolicy.requestHash("ACC-A", "ACC-C", 10_000L));
    }

    @Test
    void fixtureHasTwoAccountsWithAConstantTotal() {
        var accounts = Fixture.accounts();
        assertEquals(2, accounts.size());
        assertEquals("ACC-A", accounts.get(0).id());
        assertEquals("Asha Rao", accounts.get(0).holder());
        assertEquals("ACC-B", accounts.get(1).id());
        assertEquals("Bala Iyer", accounts.get(1).holder());
        assertEquals(200_000L, accounts.stream().mapToLong(Account::balanceMinor).sum());
        assertEquals(200_000L, accounts.stream().mapToLong(Account::openingMinor).sum());
    }

    @Test
    void ledgerEntryFactoriesUseTheBalanceAfterTheChange() {
        Account debited = new Account("ACC-A", "Asha Rao", 90_000L, 100_000L);
        Account credited = new Account("ACC-B", "Bala Iyer", 110_000L, 100_000L);
        LedgerEntry debit = LedgerEntry.debit("TRF-000001", debited, 10_000L);
        LedgerEntry credit = LedgerEntry.credit("TRF-000001", credited, 10_000L);
        assertEquals(LedgerEntry.Direction.DEBIT, debit.direction());
        assertEquals("ACC-A", debit.accountId());
        assertEquals(90_000L, debit.balanceAfterMinor());
        assertEquals(LedgerEntry.Direction.CREDIT, credit.direction());
        assertEquals("ACC-B", credit.accountId());
        assertEquals(110_000L, credit.balanceAfterMinor());
        assertEquals(10_000L, credit.amountMinor());
    }
}
