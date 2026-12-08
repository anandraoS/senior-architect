package com.senior.pocketbank.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Command;
import com.senior.pocketbank.application.port.in.TransferView;
import com.senior.pocketbank.application.service.AuditService;
import com.senior.pocketbank.application.service.QueryAccountsService;
import com.senior.pocketbank.application.service.QueryTransferService;
import com.senior.pocketbank.application.service.TransferMoneyService;
import com.senior.pocketbank.domain.DomainException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the three read-side application services (accounts, transfer, audit) against the in-memory port
 * fake. The audit tests tamper with the fake's data on purpose, to show that the summary notices it. NO Spring.
 * GENERATED / NOT EXECUTED.
 */
class QueryServicesPlainTest {

    private FakePorts ports;
    private TransferMoneyService mover;
    private QueryAccountsUseCase accounts;
    private QueryTransferUseCase transfers;
    private AuditUseCase audit;

    @BeforeEach
    void setUp() {
        ports = new FakePorts();
        mover = new TransferMoneyService(ports, ports, ports, ports, ports,
                Clock.fixed(Instant.parse("2026-03-01T10:15:30Z"), ZoneOffset.UTC));
        accounts = new QueryAccountsService(ports, ports);
        transfers = new QueryTransferService(ports);
        audit = new AuditService(ports, ports, ports);
    }

    @Test
    void accountsAreListedInIdOrderWithCurrency() {
        List<QueryAccountsUseCase.AccountView> list = accounts.listAccounts();
        assertEquals(2, list.size());
        assertEquals("ACC-A", list.get(0).id());
        assertEquals("INR", list.get(0).currency());
        assertEquals(100_000L, list.get(0).balanceMinor());
        assertEquals("ACC-B", list.get(1).id());
        assertEquals("Bala Iyer", list.get(1).holder());
    }

    @Test
    void oneAccountIsReturned() {
        QueryAccountsUseCase.AccountView view = accounts.getAccount("ACC-B");
        assertEquals("Bala Iyer", view.holder());
        assertEquals(100_000L, view.balanceMinor());
    }

    @Test
    void anIdOfTheWrongFormatIsInvalidNotMissing() {
        assertThrows(DomainException.InvalidAccountId.class, () -> accounts.getAccount("bad_id"));
        assertThrows(DomainException.InvalidAccountId.class, () -> accounts.getLedger("A".repeat(33)));
        assertTrue(ports.calls.isEmpty(), "format errors are decided before any port call");
    }

    @Test
    void anUnknownAccountIsNotFound() {
        assertThrows(DomainException.AccountNotFound.class, () -> accounts.getAccount("ACC-Z"));
        assertThrows(DomainException.AccountNotFound.class, () -> accounts.getLedger("ACC-Z"));
    }

    @Test
    void ledgerIsEmptyThenHoldsTheLinesOldestFirst() {
        assertTrue(accounts.getLedger("ACC-A").entries().isEmpty());
        mover.transfer(new Command("key-ledger-001", "ACC-A", "ACC-B", 10_000));
        mover.transfer(new Command("key-ledger-002", "ACC-B", "ACC-A", 2_500));
        QueryAccountsUseCase.LedgerView ledger = accounts.getLedger("ACC-A");
        assertEquals("ACC-A", ledger.accountId());
        assertEquals(2, ledger.entries().size());
        assertEquals("DEBIT", ledger.entries().get(0).direction());
        assertEquals(10_000L, ledger.entries().get(0).amountMinor());
        assertEquals(90_000L, ledger.entries().get(0).balanceAfterMinor());
        assertEquals("CREDIT", ledger.entries().get(1).direction());
        assertEquals(92_500L, ledger.entries().get(1).balanceAfterMinor());
        assertEquals("TRF-000001", ledger.entries().get(0).transferId());
    }

    @Test
    void aTransferIsReadBackAsTheCreatedView() {
        TransferView created = mover.transfer(new Command("key-read-00001", "ACC-A", "ACC-B", 10_000)).transfer();
        assertEquals(created, transfers.getTransfer("TRF-000001"));
    }

    @Test
    void unknownAndIllFormedTransferIdsAreNotFound() {
        assertThrows(DomainException.TransferNotFound.class, () -> transfers.getTransfer("TRF-999999"));
        assertThrows(DomainException.TransferNotFound.class, () -> transfers.getTransfer("abc"));
        assertThrows(DomainException.TransferNotFound.class, () -> transfers.getTransfer("trf-000001"));
    }

    @Test
    void freshFixtureIsBalanced() {
        AuditUseCase.Summary summary = audit.summary();
        assertEquals(2L, summary.accounts());
        assertEquals(200_000L, summary.totalMinor());
        assertEquals(200_000L, summary.openingTotalMinor());
        assertTrue(summary.balanced());
        assertEquals(0L, summary.transfers());
        assertEquals(0L, summary.ledgerEntries());
    }

    @Test
    void auditStaysBalancedAfterTransfersAndRejections() {
        mover.transfer(new Command("key-audit-0001", "ACC-A", "ACC-B", 10_000));
        mover.transfer(new Command("key-audit-0002", "ACC-B", "ACC-A", 2_500));
        assertThrows(DomainException.InsufficientFunds.class,
                () -> mover.transfer(new Command("key-audit-0003", "ACC-A", "ACC-B", 100_000_000L)));
        mover.transfer(new Command("key-audit-0001", "ACC-A", "ACC-B", 10_000));
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals(2L, summary.transfers());
        assertEquals(4L, summary.ledgerEntries());
        assertEquals(200_000L, summary.totalMinor());
    }

    @Test
    void auditNoticesABalanceThatDoesNotMatchTheLedger() {
        mover.transfer(new Command("key-tamper-001", "ACC-A", "ACC-B", 10_000));
        // Tamper: move money between the balances without a ledger line. The total is still 200000.
        ports.accounts.put("ACC-A", ports.accounts.get("ACC-A").withBalance(80_000L));
        ports.accounts.put("ACC-B", ports.accounts.get("ACC-B").withBalance(120_000L));
        AuditUseCase.Summary summary = audit.summary();
        assertEquals(200_000L, summary.totalMinor());
        assertFalse(summary.balanced(), "per-account opening + credits - debits no longer equals the balance");
    }

    @Test
    void auditNoticesAMissingLedgerLine() {
        mover.transfer(new Command("key-tamper-002", "ACC-A", "ACC-B", 10_000));
        ports.ledger.remove(ports.ledger.size() - 1);
        AuditUseCase.Summary summary = audit.summary();
        assertEquals(1L, summary.ledgerEntries());
        assertFalse(summary.balanced(), "ledger entries must be twice the transfers");
    }

    @Test
    void auditNoticesCreatedMoney() {
        ports.accounts.put("ACC-A", ports.accounts.get("ACC-A").withBalance(100_001L));
        AuditUseCase.Summary summary = audit.summary();
        assertEquals(200_001L, summary.totalMinor());
        assertFalse(summary.balanced());
    }
}
