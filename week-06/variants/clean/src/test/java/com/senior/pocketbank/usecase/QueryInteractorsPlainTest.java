package com.senior.pocketbank.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.Direction;
import com.senior.pocketbank.entity.InvalidAccountIdException;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferNotFoundException;

/**
 * Plain test of the query interactors ({@code GetAccounts}, {@code GetAccount}, {@code GetLedger}, {@code GetTransfer},
 * {@code GetAuditSummary}) against the hand-written {@link FakeBank}. No Spring, no database.
 */
class QueryInteractorsPlainTest {

    private final FakeBank bank = new FakeBank();
    private final GetAccounts getAccounts = new GetAccounts(bank.accounts());
    private final GetAccount getAccount = new GetAccount(bank.accounts());
    private final GetLedger getLedger = new GetLedger(bank.accounts(), bank.ledger());
    private final GetTransfer getTransfer = new GetTransfer(bank.transfers());
    private final GetAuditSummary getAudit = new GetAuditSummary(bank.accounts(), bank.transfers(), bank.ledger(),
            bank.transactions());
    private final TransferMoneyInteractor transfer = new TransferMoneyInteractor(bank.accounts(), bank.transfers(),
            bank.ledger(), bank.transactions(), new ScriptedFaultPoint(),
            Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    private TransferResponse transfer(String key, String from, String to, long amount) {
        RecordingTransferOutput output = new RecordingTransferOutput();
        transfer.execute(new TransferRequest(key, from, to, amount), output);
        return output.response();
    }

    @Test
    void accountListHoldsTheFixtureAscendingById() {
        List<AccountResponse> accounts = getAccounts.execute();
        assertEquals(2, accounts.size());
        assertEquals(new AccountResponse("ACC-A", "Asha Rao", 100_000L), accounts.get(0));
        assertEquals(new AccountResponse("ACC-B", "Bala Iyer", 100_000L), accounts.get(1));
    }

    @Test
    void oneAccountIsReturnedWithItsCurrentBalance() {
        transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(90_000L, getAccount.execute("ACC-A").balanceMinor());
        assertEquals("Bala Iyer", getAccount.execute("ACC-B").holder());
    }

    @Test
    void malformedAccountIdIsRefusedBeforeAnyLookup() {
        for (String id : new String[] {"bad_id", "A".repeat(33), ""}) {
            assertThrows(InvalidAccountIdException.class, () -> getAccount.execute(id), "id '" + id + "'");
        }
    }

    @Test
    void unknownAccountIsNotFound() {
        assertThrows(AccountNotFoundException.class, () -> getAccount.execute("ACC-Z"));
    }

    @Test
    void ledgerOfAFreshAccountIsEmpty() {
        LedgerResponse ledger = getLedger.execute("ACC-A");
        assertEquals("ACC-A", ledger.accountId());
        assertTrue(ledger.entries().isEmpty());
    }

    @Test
    void ledgerListsTheLinesOldestFirst() {
        TransferResponse first = transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        TransferResponse second = transfer("key-0002-ok", "ACC-B", "ACC-A", 2_500);
        List<LedgerEntry> entries = getLedger.execute("ACC-A").entries();
        assertEquals(2, entries.size());
        assertEquals(new LedgerEntry(first.transferId(), "ACC-A", Direction.DEBIT, 10_000L, 90_000L), entries.get(0));
        assertEquals(new LedgerEntry(second.transferId(), "ACC-A", Direction.CREDIT, 2_500L, 92_500L), entries.get(1));
    }

    @Test
    void ledgerRefusesAMalformedAccountId() {
        assertThrows(InvalidAccountIdException.class, () -> getLedger.execute("bad_id"));
    }

    @Test
    void ledgerOfAnUnknownAccountIsNotFoundAndNotEmpty() {
        assertThrows(AccountNotFoundException.class, () -> getLedger.execute("ACC-Z"));
    }

    @Test
    void storedTransferIsReturnedWithTheCreatedFields() {
        TransferResponse created = transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(created, getTransfer.execute(created.transferId()));
    }

    @Test
    void illFormedTransferIdIsNotFound() {
        transfer("key-0001-ok", "ACC-A", "ACC-B", 100);
        for (String id : new String[] {"abc", "TRF-12345", "TRF-1234567", "trf-000001", "TRF-00000a"}) {
            assertThrows(TransferNotFoundException.class, () -> getTransfer.execute(id), "id " + id);
        }
    }

    @Test
    void unknownTransferIdIsNotFound() {
        assertThrows(TransferNotFoundException.class, () -> getTransfer.execute("TRF-999999"));
    }

    @Test
    void auditOfAFreshBankIsBalancedAndEmpty() {
        AuditResponse audit = getAudit.execute();
        assertEquals(new AuditResponse(2, 200_000L, 200_000L, true, 0L, 0L), audit);
    }

    @Test
    void auditStaysBalancedAfterSeveralTransfers() {
        transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        transfer("key-0002-ok", "ACC-B", "ACC-A", 2_500);
        transfer("key-0003-ok", "ACC-A", "ACC-B", 99);
        AuditResponse audit = getAudit.execute();
        assertTrue(audit.balanced());
        assertEquals(3L, audit.transfers());
        assertEquals(6L, audit.ledgerEntries());
        assertEquals(200_000L, audit.totalMinor());
    }

    @Test
    void auditDetectsABalanceThatDoesNotMatchTheLedger() {
        transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        // money created out of thin air: the total grows and the account no longer reconciles with its ledger
        bank.tamperBalance("ACC-A", 95_000L);
        AuditResponse audit = getAudit.execute();
        assertFalse(audit.balanced());
        assertEquals(205_000L, audit.totalMinor());
        assertEquals(200_000L, audit.openingTotalMinor());
    }

    @Test
    void auditReadsEverythingInsideOneUnitOfWork() {
        getAudit.execute();
        assertEquals(1, bank.unitsStarted());
    }
}
