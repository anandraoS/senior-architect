package com.senior.pocketbank.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.support.FakeWorld;

/**
 * Plain test (no Spring, no database) of the read and lab application services: account queries, the audit and the lab
 * use cases, all over the in-memory fakes of the domain ring's interfaces.
 */
class QueryApplicationServicesPlainTest {

    private FakeWorld world;
    private TransferApplicationService transfers;

    @BeforeEach
    void setUp() {
        world = FakeWorld.seeded();
        transfers = world.transferService();
    }

    private static void assertCode(Class<? extends ApplicationException> type, String code, Executable call) {
        ApplicationException failure = assertThrows(type, call);
        assertEquals(code, failure.code());
    }

    private void transfer(String key, String from, String to, long amount) {
        transfers.transfer(new TransferCommand(key, from, to, amount));
    }

    // ---- accounts and ledger ----------------------------------------------------------------------------------------

    @Test
    void accountListIsOrderedByIdAndCarriesTheCurrency() {
        List<AccountView> list = world.accountService().list();
        assertEquals(2, list.size());
        assertEquals(new AccountView("ACC-A", "Asha Rao", "INR", 100_000), list.get(0));
        assertEquals(new AccountView("ACC-B", "Bala Iyer", "INR", 100_000), list.get(1));
        assertEquals(1, world.readOnlyCalls, "reads run in a read-only unit of work");
    }

    @Test
    void oneAccountIsReadById() {
        assertEquals("Bala Iyer", world.accountService().get("ACC-B").holder());
    }

    @Test
    void malformedAccountIdIsInvalidAndUnknownIsNotFound() {
        AccountApplicationService accounts = world.accountService();
        assertCode(InvalidInputException.class, "invalid_account_id", () -> accounts.get("bad_id"));
        assertCode(InvalidInputException.class, "invalid_account_id", () -> accounts.get("A".repeat(33)));
        assertCode(InvalidInputException.class, "invalid_account_id", () -> accounts.ledger("bad_id"));
        assertCode(NotFoundException.class, "account_not_found", () -> accounts.get("ACC-Z"));
        assertCode(NotFoundException.class, "account_not_found", () -> accounts.ledger("ACC-Z"));
    }

    @Test
    void ledgerIsOldestFirstWithBalanceAfter() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        transfer("plain-key-0002", "ACC-B", "ACC-A", 2_500);
        LedgerView ledger = world.accountService().ledger("ACC-A");
        assertEquals("ACC-A", ledger.accountId());
        assertEquals(List.of(
                new LedgerEntryView("TRF-000001", "DEBIT", 10_000, 90_000),
                new LedgerEntryView("TRF-000002", "CREDIT", 2_500, 92_500)), ledger.entries());
    }

    @Test
    void ledgerOfAFreshAccountIsEmpty() {
        assertTrue(world.accountService().ledger("ACC-B").entries().isEmpty());
    }

    // ---- audit ---------------------------------------------------------------------------------------------------

    @Test
    void freshBooksAreBalanced() {
        AuditSummary audit = world.auditService().summary();
        assertEquals(new AuditSummary(2, 200_000, 200_000, true, 0, 0), audit);
    }

    @Test
    void booksStayBalancedAfterTransfers() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        transfer("plain-key-0002", "ACC-B", "ACC-A", 99);
        AuditSummary audit = world.auditService().summary();
        assertTrue(audit.balanced());
        assertEquals(2, audit.transfers());
        assertEquals(4, audit.ledgerEntries());
        assertEquals(200_000, audit.totalMinor());
    }

    @Test
    void auditRunsInOneReadOnlyUnitOfWork() {
        world.auditService().summary();
        assertEquals(1, world.readOnlyCalls);
        assertEquals(0, world.begun);
    }

    @Test
    void auditDetectsABalanceThatTheLedgerDoesNotExplain() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        world.tamperAccount(new Account("ACC-A", "Asha Rao", 91_000, 100_000));
        world.tamperAccount(new Account("ACC-B", "Bala Iyer", 109_000, 100_000));
        AuditSummary audit = world.auditService().summary();
        assertEquals(200_000, audit.totalMinor(), "the total still adds up");
        assertFalse(audit.balanced(), "but the per-account check catches the tampering");
    }

    @Test
    void auditDetectsAnExtraLedgerLine() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        world.tamperLedger(new LedgerEntry("TRF-000001", "ACC-A", LedgerEntry.Direction.DEBIT, 1, 1));
        assertFalse(world.auditService().summary().balanced(), "three lines for one transfer is not two per transfer");
    }

    @Test
    void auditDetectsMoneyCreatedFromNothing() {
        world.tamperAccount(new Account("ACC-A", "Asha Rao", 150_000, 100_000));
        AuditSummary audit = world.auditService().summary();
        assertEquals(250_000, audit.totalMinor());
        assertFalse(audit.balanced());
    }

    // ---- lab ---------------------------------------------------------------------------------------------------

    @Test
    void labInfoNamesTheVariantAndTheTransactionPlacement() {
        LabInfo info = world.labService().info();
        assertEquals("onion", info.variant());
        assertEquals("memory", info.persistence());
        assertEquals("application service uses the UnitOfWork interface owned by the domain ring",
                info.transactionPlacement());
        assertEquals("NONE", info.failureAt());
        assertTrue(info.labEnabled());
    }

    @Test
    void armFailureAcceptsTheThreeNamesAndRefusesTheRest() {
        LabApplicationService lab = world.labService();
        assertEquals("AFTER_DEBIT", lab.armFailure("AFTER_DEBIT").failureAt());
        assertEquals(FailurePoint.AFTER_DEBIT, world.fault.current());
        assertEquals("AFTER_CREDIT", lab.armFailure("AFTER_CREDIT").failureAt());
        assertEquals("NONE", lab.armFailure("NONE").failureAt());
        lab.armFailure("AFTER_DEBIT");
        assertCode(InvalidInputException.class, "invalid_request", () -> lab.armFailure("BOGUS"));
        assertCode(InvalidInputException.class, "invalid_request", () -> lab.armFailure("AFTER_"));
        assertCode(InvalidInputException.class, "invalid_request", () -> lab.armFailure(null));
        assertEquals(FailurePoint.AFTER_DEBIT, world.fault.current(), "a refused value leaves the armed point alone");
    }

    @Test
    void resetRestoresTheFixtureAndDisarmsTheFailure() {
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        world.fault.arm(FailurePoint.AFTER_CREDIT);
        ResetResult result = world.labService().reset();
        assertEquals(new ResetResult("reset", 2), result);
        assertEquals(100_000, world.balanceOf("ACC-A"));
        assertEquals(0, world.transferCount());
        assertTrue(world.ledgerEntries().isEmpty());
        assertEquals(FailurePoint.NONE, world.fault.current());
        transfer("plain-key-0001", "ACC-A", "ACC-B", 10_000);
        assertEquals("TRF-000001", world.transfers.findById("TRF-000001").orElseThrow().id(),
                "the sequence restarted at 1 and the key is free again");
    }
}
