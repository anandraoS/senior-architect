package com.senior.pocketbank.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Plain test (no Spring, no container) of the centre ring: the model values and their invariants. Runs in milliseconds
 * because the model depends on nothing but the JDK, which is the point of the innermost ring.
 */
class AccountModelPlainTest {

    @Test
    void wellFormedAccountIdsAreAccepted() {
        assertTrue(Account.isValidId("ACC-A"));
        assertTrue(Account.isValidId("a"));
        assertTrue(Account.isValidId("A".repeat(32)));
        assertTrue(Account.isValidId("x-1-Y-2"));
    }

    @Test
    void malformedAccountIdsAreRejected() {
        assertFalse(Account.isValidId(null));
        assertFalse(Account.isValidId(""));
        assertFalse(Account.isValidId("A".repeat(33)));
        assertFalse(Account.isValidId("bad_id"));
        assertFalse(Account.isValidId("ACC A"));
        assertFalse(Account.isValidId("ACC-A\n"));
    }

    @Test
    void accountRefusesANegativeBalanceOrOpening() {
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", "Asha Rao", -1, 100));
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", "Asha Rao", 100, -1));
    }

    @Test
    void accountRefusesAMalformedIdOrBlankHolder() {
        assertThrows(IllegalArgumentException.class, () -> new Account("bad_id", "Asha Rao", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", " ", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Account("ACC-A", null, 1, 1));
    }

    @Test
    void withBalanceReturnsANewValueAndKeepsTheRest() {
        Account original = new Account("ACC-A", "Asha Rao", 1000, 1000);
        Account changed = original.withBalance(250);
        assertEquals(1000, original.balanceMinor(), "the original is immutable");
        assertEquals(250, changed.balanceMinor());
        assertEquals("ACC-A", changed.id());
        assertEquals("Asha Rao", changed.holder());
        assertEquals(1000, changed.openingMinor(), "the opening balance never changes");
    }

    @Test
    void transferIdsAreSixDigitsFromTheSequence() {
        assertEquals("TRF-000001", Transfer.idFor(1));
        assertEquals("TRF-000042", Transfer.idFor(42));
        assertEquals("TRF-123456", Transfer.idFor(123456));
        assertTrue(Transfer.isValidId("TRF-000001"));
        assertFalse(Transfer.isValidId("TRF-00001"));
        assertFalse(Transfer.isValidId("TRF-0000001"));
        assertFalse(Transfer.isValidId("trf-000001"));
        assertFalse(Transfer.isValidId("TRF-00000a"));
        assertFalse(Transfer.isValidId(null));
    }

    @Test
    void demoFixtureHasTwoAccountsWithOneThousandRupeesEach() {
        List<Account> fixture = DemoAccounts.fixture();
        assertEquals(2, fixture.size());
        assertEquals("ACC-A", fixture.get(0).id());
        assertEquals("Asha Rao", fixture.get(0).holder());
        assertEquals("ACC-B", fixture.get(1).id());
        assertEquals("Bala Iyer", fixture.get(1).holder());
        for (Account account : fixture) {
            assertEquals(100_000L, account.balanceMinor());
            assertEquals(100_000L, account.openingMinor());
        }
        assertEquals("INR", Account.CURRENCY);
    }
}
