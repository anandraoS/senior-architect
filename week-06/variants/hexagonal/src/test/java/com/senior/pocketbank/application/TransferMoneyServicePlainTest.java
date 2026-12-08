package com.senior.pocketbank.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Command;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Result;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.service.TransferMoneyService;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.LedgerEntry;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of {@code TransferMoneyService} against the in-memory port fake: NO Spring, NO transaction, NO database.
 * That the service can be built with six constructor arguments and tested like this is the testability claim of the
 * hexagonal variant. GENERATED / NOT EXECUTED.
 */
class TransferMoneyServicePlainTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:15:30.987654Z");

    private FakePorts ports;
    private TransferMoneyService service;

    @BeforeEach
    void setUp() {
        ports = new FakePorts();
        service = new TransferMoneyService(ports, ports, ports, ports, ports, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Command cmd(String key, String from, String to, long amount) {
        return new Command(key, from, to, amount);
    }

    @Test
    void standardTransferMovesMoneyAndWritesTheRecords() {
        Result result = service.transfer(cmd("key-standard-1", "ACC-A", "ACC-B", 10_000));
        assertFalse(result.replayed());
        assertEquals("TRF-000001", result.transfer().transferId());
        assertEquals("COMPLETED", result.transfer().status());
        assertEquals(90_000L, result.transfer().fromBalanceMinor());
        assertEquals(110_000L, result.transfer().toBalanceMinor());
        assertEquals(90_000L, ports.balance("ACC-A"));
        assertEquals(110_000L, ports.balance("ACC-B"));
        assertEquals(1, ports.transfersById.size());
        assertEquals(2, ports.ledger.size());
        assertEquals(LedgerEntry.Direction.DEBIT, ports.ledger.get(0).direction());
        assertEquals(LedgerEntry.Direction.CREDIT, ports.ledger.get(1).direction());
    }

    @Test
    void createdAtIsUtcTruncatedToSeconds() {
        Result result = service.transfer(cmd("key-time-0001", "ACC-A", "ACC-B", 100));
        assertEquals("2026-03-01T10:15:30Z", result.transfer().createdAt());
    }

    @Test
    void stepsRunInTheDocumentedOrder() {
        service.transfer(cmd("key-order-001", "ACC-A", "ACC-B", 100));
        assertEquals(List.of(
                "findByKey", "loadPair", "findByKey", "nextId", "saveTransfer",
                "saveAccount:ACC-A", "reach:AFTER_DEBIT",
                "saveAccount:ACC-B", "append:DEBIT", "append:CREDIT", "reach:AFTER_CREDIT"), ports.calls);
    }

    @Test
    void replayReturnsTheStoredTransferAndMovesNoMoney() {
        Result first = service.transfer(cmd("key-replay-001", "ACC-A", "ACC-B", 10_000));
        ports.calls.clear();
        Result replay = service.transfer(cmd("key-replay-001", "ACC-A", "ACC-B", 10_000));
        assertTrue(replay.replayed());
        assertEquals(first.transfer(), replay.transfer());
        assertEquals(90_000L, ports.balance("ACC-A"));
        assertEquals(1, ports.transfersById.size());
        assertEquals(2, ports.ledger.size());
        assertEquals(List.of("findByKey"), ports.calls, "a replay touches nothing but the key lookup");
    }

    @Test
    void replayWinsEvenWhenTheAccountIsEmptiedAfterwards() {
        Result first = service.transfer(cmd("key-empty-0001", "ACC-A", "ACC-B", 100_000));
        assertEquals(0L, ports.balance("ACC-A"));
        Result replay = service.transfer(cmd("key-empty-0001", "ACC-A", "ACC-B", 100_000));
        assertTrue(replay.replayed(), "the idempotency lookup comes before the funds check");
        assertEquals(first.transfer(), replay.transfer());
    }

    @Test
    void sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds() {
        Command command = cmd("key-race-00001", "ACC-A", "ACC-B", 100_000);
        // A concurrent request with the same key commits (and empties ACC-A) while this one waits for the account lock.
        ports.onLoadPair = () -> {
            ports.onLoadPair = null;
            service.transfer(command);
        };
        Result result = service.transfer(command);
        assertTrue(result.replayed(), "the key is looked up again after the lock: a replay, not insufficient_funds");
        assertEquals(0L, ports.balance("ACC-A"));
        assertEquals(1, ports.transfersById.size());
        assertEquals(2, ports.ledger.size());
    }

    @Test
    void sameKeyWithAnotherRequestIsAReuse() {
        service.transfer(cmd("key-reuse-0001", "ACC-A", "ACC-B", 10_000));
        assertThrows(DomainException.IdempotencyKeyReused.class,
                () -> service.transfer(cmd("key-reuse-0001", "ACC-A", "ACC-B", 5_000)));
        assertThrows(DomainException.IdempotencyKeyReused.class,
                () -> service.transfer(cmd("key-reuse-0001", "ACC-B", "ACC-A", 10_000)));
        assertEquals(90_000L, ports.balance("ACC-A"));
    }

    @Test
    void insufficientFundsWritesNothingAndStoresNoKey() {
        assertThrows(DomainException.InsufficientFunds.class,
                () -> service.transfer(cmd("key-funds-0001", "ACC-A", "ACC-B", 100_001)));
        assertEquals(100_000L, ports.balance("ACC-A"));
        assertTrue(ports.transfersById.isEmpty());
        assertTrue(ports.ledger.isEmpty());
        assertEquals(0L, ports.sequence, "no id was reserved before the funds check");
        Result later = service.transfer(cmd("key-funds-0001", "ACC-A", "ACC-B", 100));
        assertFalse(later.replayed(), "the rejected request stored no key");
    }

    @Test
    void transferOfExactlyTheBalanceSucceeds() {
        Result result = service.transfer(cmd("key-exact-0001", "ACC-A", "ACC-B", 100_000));
        assertEquals(0L, result.transfer().fromBalanceMinor());
        assertEquals(200_000L, result.transfer().toBalanceMinor());
    }

    @Test
    void unknownSourceOrTargetAccountIsNotFound() {
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-from-00001", "ACC-Z", "ACC-B", 100)));
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-to-0000001", "ACC-A", "ACC-Z", 100)));
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-bad-id-001", "bad_id", "ACC-B", 100)));
        assertTrue(ports.transfersById.isEmpty());
        assertEquals(100_000L, ports.balance("ACC-A"));
    }

    @Test
    void validationHappensBeforeAnyPortCall() {
        assertThrows(DomainException.InvalidAmount.class, () -> service.transfer(cmd("key-valid-0001", "ACC-A", "ACC-B", 0)));
        assertThrows(DomainException.SameAccount.class, () -> service.transfer(cmd("key-valid-0002", "ACC-A", "ACC-A", 5)));
        assertThrows(DomainException.IdempotencyKeyRequired.class, () -> service.transfer(cmd(null, "ACC-A", "ACC-B", 5)));
        assertThrows(DomainException.InvalidIdempotencyKey.class, () -> service.transfer(cmd("x", "ACC-A", "ACC-B", 5)));
        assertTrue(ports.calls.isEmpty(), "rejected before the first port call: " + ports.calls);
    }

    @Test
    void checksRunInTheContractOrder() {
        assertThrows(DomainException.IdempotencyKeyRequired.class, () -> service.transfer(cmd(null, "ACC-A", "ACC-B", 0)));
        assertThrows(DomainException.InvalidIdempotencyKey.class, () -> service.transfer(cmd("x", "ACC-A", "ACC-B", 0)));
        assertThrows(DomainException.InvalidAmount.class, () -> service.transfer(cmd("key-order-0001", "ACC-A", "ACC-A", 0)));
        assertThrows(DomainException.InvalidAmount.class, () -> service.transfer(cmd("key-order-0002", "ACC-Z", "ACC-B", 0)));
        assertThrows(DomainException.SameAccount.class, () -> service.transfer(cmd("key-order-0003", "ACC-Z", "ACC-Z", 100)));
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-order-0004", "ACC-A", "ACC-Z", 100_000_000L)));
    }

    @Test
    void failureAfterDebitPropagatesAfterTheDebitWasApplied() {
        ports.failAt = FailurePoint.AFTER_DEBIT;
        assertThrows(InjectedFailureException.class, () -> service.transfer(cmd("key-fault-0001", "ACC-A", "ACC-B", 10_000)));
        // The plain fake has no rollback: this shows WHERE the failure fires; the rollback is the decorator's job.
        assertEquals(90_000L, ports.balance("ACC-A"), "the debit side was applied");
        assertEquals(100_000L, ports.balance("ACC-B"), "the credit side was not");
        assertTrue(ports.ledger.isEmpty(), "no ledger line yet");
    }

    @Test
    void failureAfterCreditPropagatesAfterBothSidesAndBothLedgerLines() {
        ports.failAt = FailurePoint.AFTER_CREDIT;
        assertThrows(InjectedFailureException.class, () -> service.transfer(cmd("key-fault-0002", "ACC-A", "ACC-B", 10_000)));
        assertEquals(90_000L, ports.balance("ACC-A"));
        assertEquals(110_000L, ports.balance("ACC-B"));
        assertEquals(2, ports.ledger.size());
        assertEquals(1, ports.transfersById.size());
    }

    @Test
    void anArmedFailureDoesNotMaskValidationErrors() {
        ports.failAt = FailurePoint.AFTER_DEBIT;
        assertThrows(DomainException.InvalidAmount.class, () -> service.transfer(cmd("key-armed-0001", "ACC-A", "ACC-B", 0)));
        assertThrows(DomainException.InsufficientFunds.class,
                () -> service.transfer(cmd("key-armed-0002", "ACC-A", "ACC-B", 100_001)));
        assertThrows(DomainException.AccountNotFound.class,
                () -> service.transfer(cmd("key-armed-0003", "ACC-Z", "ACC-B", 100)));
    }
}
