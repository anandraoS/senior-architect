package com.senior.pocketbank.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Plain test of the {@link Account} entity, the {@link Identifiers} formats and the {@link Fixture}. No Spring. */
class AccountPlainTest {

    private static Account account(long balance) {
        return new Account("ACC-A", "Asha Rao", balance, 1_000L);
    }

    @Test
    void debitLowersTheBalanceAndKeepsEverythingElse() {
        Account after = account(500).debit(200);
        assertEquals(300L, after.balanceMinor());
        assertEquals("ACC-A", after.id());
        assertEquals("Asha Rao", after.holder());
        assertEquals(1_000L, after.openingMinor());
    }

    @Test
    void creditRaisesTheBalance() {
        assertEquals(700L, account(500).credit(200).balanceMinor());
    }

    @Test
    void entityIsImmutableSoTheOriginalKeepsItsBalance() {
        Account original = account(500);
        original.debit(100);
        original.credit(100);
        assertEquals(500L, original.balanceMinor());
    }

    @Test
    void debitOfExactlyTheBalanceIsAllowedAndOneMoreIsRefused() {
        assertEquals(0L, account(500).debit(500).balanceMinor());
        assertThrows(InsufficientFundsException.class, () -> account(500).debit(501));
    }

    @Test
    void nonPositiveAmountsAreProgrammingErrors() {
        assertThrows(IllegalArgumentException.class, () -> account(500).debit(0));
        assertThrows(IllegalArgumentException.class, () -> account(500).credit(-1));
    }

    @Test
    void anAccountCanNeverBeBuiltWithANegativeBalance() {
        assertThrows(IllegalArgumentException.class, () -> account(-1));
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", "Asha Rao", 0, -1));
    }

    @Test
    void accountIdFormat() {
        for (String valid : List.of("ACC-A", "a", "A-1-b-2", "0".repeat(32))) {
            assertTrue(Identifiers.isAccountId(valid), valid);
        }
        for (String invalid : List.of("", "bad_id", "has space", "A".repeat(33), "ACC-A\n", "ACC/A")) {
            assertFalse(Identifiers.isAccountId(invalid), "'" + invalid + "'");
        }
        assertFalse(Identifiers.isAccountId(null));
    }

    @Test
    void transferIdFormat() {
        assertTrue(Identifiers.isTransferId("TRF-000001"));
        for (String invalid : List.of("TRF-12345", "TRF-1234567", "trf-000001", "TRF-00000a", "TRF-000001 ", "")) {
            assertFalse(Identifiers.isTransferId(invalid), "'" + invalid + "'");
        }
        assertFalse(Identifiers.isTransferId(null));
    }

    @Test
    void fixtureHoldsTwoAccountsWorthTwoHundredThousandInTotal() {
        List<Account> accounts = Fixture.accounts();
        assertEquals(List.of("ACC-A", "ACC-B"), accounts.stream().map(Account::id).toList());
        assertEquals(200_000L, accounts.stream().mapToLong(Account::balanceMinor).sum());
        assertTrue(accounts.stream().allMatch(a -> a.balanceMinor() == a.openingMinor()));
    }
}
