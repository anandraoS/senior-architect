package com.senior.pocketbank.core.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.InsufficientFundsException;
import com.senior.pocketbank.core.model.InvalidAmountException;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.SameAccountException;
import com.senior.pocketbank.core.model.Transfer;

/**
 * Plain test (no Spring, no database, no fakes needed) of the domain service: the business rules of a transfer run as
 * ordinary method calls on ordinary values.
 */
class TransferDomainServicePlainTest {

    private final TransferDomainService domain = new TransferDomainService();
    private final Account asha = new Account("ACC-A", "Asha Rao", 100_000, 100_000);
    private final Account bala = new Account("ACC-B", "Bala Iyer", 100_000, 100_000);

    @Test
    void amountBoundariesAreInclusive() {
        assertDoesNotThrow(() -> domain.validateRequest("ACC-A", "ACC-B", 1));
        assertDoesNotThrow(() -> domain.validateRequest("ACC-A", "ACC-B", 100_000_000L));
    }

    @Test
    void amountOutsideTheRangeIsRejected() {
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-B", 0));
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-B", -5));
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-B", 100_000_001L));
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-B", Long.MIN_VALUE));
    }

    @Test
    void sameAccountIsRejectedAfterTheAmountCheck() {
        assertThrows(SameAccountException.class, () -> domain.validateRequest("ACC-A", "ACC-A", 100));
        assertThrows(InvalidAmountException.class, () -> domain.validateRequest("ACC-A", "ACC-A", 0),
                "the amount is judged before the accounts");
    }

    @Test
    void planDebitsTheSourceAndCreditsTheTarget() {
        TransferDomainService.Plan plan = domain.plan(asha, bala, 10_000);
        assertEquals(90_000, plan.source().balanceMinor());
        assertEquals(110_000, plan.target().balanceMinor());
        assertEquals(10_000, plan.amountMinor());
        assertEquals(200_000, plan.source().balanceMinor() + plan.target().balanceMinor(), "no money is created");
    }

    @Test
    void planDoesNotChangeTheInputAccounts() {
        domain.plan(asha, bala, 10_000);
        assertEquals(100_000, asha.balanceMinor());
        assertEquals(100_000, bala.balanceMinor());
    }

    @Test
    void transferOfExactlyTheBalanceIsAllowed() {
        TransferDomainService.Plan plan = domain.plan(asha, bala, 100_000);
        assertEquals(0, plan.source().balanceMinor());
        assertEquals(200_000, plan.target().balanceMinor());
    }

    @Test
    void oneUnitMoreThanTheBalanceIsRefused() {
        assertThrows(InsufficientFundsException.class, () -> domain.plan(asha, bala, 100_001));
    }

    @Test
    void transferRecordCarriesTheNewBalancesAndTheFingerprint() {
        TransferDomainService.Plan plan = domain.plan(asha, bala, 10_000);
        Transfer transfer = domain.transferOf("TRF-000001", "key-0000001", "hash", plan, "2026-01-02T03:04:05Z");
        assertEquals("TRF-000001", transfer.id());
        assertEquals("key-0000001", transfer.idempotencyKey());
        assertEquals("hash", transfer.requestHash());
        assertEquals("ACC-A", transfer.fromAccount());
        assertEquals("ACC-B", transfer.toAccount());
        assertEquals(10_000, transfer.amountMinor());
        assertEquals(90_000, transfer.fromBalanceMinor());
        assertEquals(110_000, transfer.toBalanceMinor());
        assertEquals("2026-01-02T03:04:05Z", transfer.createdAt());
    }

    @Test
    void ledgerLinesAreOneDebitAndOneCreditWithTheBalanceAfter() {
        TransferDomainService.Plan plan = domain.plan(asha, bala, 10_000);
        Transfer transfer = domain.transferOf("TRF-000001", "key-0000001", "hash", plan, "2026-01-02T03:04:05Z");
        LedgerEntry debit = domain.debitEntry(transfer);
        LedgerEntry credit = domain.creditEntry(transfer);
        assertEquals(LedgerEntry.Direction.DEBIT, debit.direction());
        assertEquals("ACC-A", debit.accountId());
        assertEquals(90_000, debit.balanceAfterMinor());
        assertEquals(LedgerEntry.Direction.CREDIT, credit.direction());
        assertEquals("ACC-B", credit.accountId());
        assertEquals(110_000, credit.balanceAfterMinor());
        assertEquals("TRF-000001", debit.transferId());
        assertEquals("TRF-000001", credit.transferId());
        assertEquals(10_000, debit.amountMinor());
        assertEquals(10_000, credit.amountMinor());
    }
}
