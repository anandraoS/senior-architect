package com.senior.pocketbank.adapter.persistence.memory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import com.senior.pocketbank.usecase.GetAuditSummary;
import com.senior.pocketbank.usecase.RecordingTransferOutput;
import com.senior.pocketbank.usecase.ScriptedFaultPoint;
import com.senior.pocketbank.usecase.TransferMoneyInteractor;
import com.senior.pocketbank.usecase.TransferRequest;

/**
 * Test helper: the production memory adapter wired by hand (no Spring) under the REAL interactors, with a scripted fault
 * point. The adapter tests use it to prove rollback, ordering and locking against the actual adapter code.
 */
final class MemoryWorld {

    final MemoryStore store = new MemoryStore();
    final MemoryAccountGateway accounts = new MemoryAccountGateway(store);
    final MemoryTransferGateway transfers = new MemoryTransferGateway(store);
    final MemoryLedgerGateway ledger = new MemoryLedgerGateway(store);
    final MemoryFixtureGateway fixtures = new MemoryFixtureGateway(store);
    final MemoryTransactionBoundary transactions = new MemoryTransactionBoundary(store);
    final ScriptedFaultPoint faults = new ScriptedFaultPoint();
    final TransferMoneyInteractor interactor = new TransferMoneyInteractor(accounts, transfers, ledger, transactions, faults,
            Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
    final GetAuditSummary audit = new GetAuditSummary(accounts, transfers, ledger, transactions);

    /** Runs one transfer through the real interactor and returns what it reported. */
    RecordingTransferOutput transfer(String key, String from, String to, long amountMinor) {
        RecordingTransferOutput output = new RecordingTransferOutput();
        interactor.execute(new TransferRequest(key, from, to, amountMinor), output);
        return output;
    }

    /** Balance of one account. */
    long balance(String accountId) {
        return accounts.findById(accountId).orElseThrow().balanceMinor();
    }
}
