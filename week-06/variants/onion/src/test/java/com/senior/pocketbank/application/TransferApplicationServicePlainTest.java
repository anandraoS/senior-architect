package com.senior.pocketbank.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.service.IdempotencyHasher;
import com.senior.pocketbank.support.FakeWorld;

/**
 * Plain test (no Spring, no database, no mocking library) of the application service. The service runs against hand-written
 * in-memory fakes of the domain ring's repository interfaces and a fake unit of work: the testability claim of the onion
 * variant. The order of checks, idempotency, rollback and the single unit of work are all proven here, without a server.
 */
class TransferApplicationServicePlainTest {

    private static final String KEY = "plain-key-0001";

    private FakeWorld world;
    private TransferApplicationService service;

    @BeforeEach
    void setUp() {
        world = FakeWorld.seeded();
        service = world.transferService();
    }

    private static TransferCommand cmd(String key, String from, String to, long amount) {
        return new TransferCommand(key, from, to, amount);
    }

    private static void assertCode(Class<? extends ApplicationException> type, String code, Executable call) {
        ApplicationException failure = assertThrows(type, call);
        assertEquals(code, failure.code());
    }

    @Test
    void standardTransferMovesMoneyAndWritesOneDebitAndOneCredit() {
        TransferResult result = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertFalse(result.replayed());
        TransferView view = result.transfer();
        assertEquals("COMPLETED", view.status());
        assertEquals("ACC-A", view.fromAccount());
        assertEquals("ACC-B", view.toAccount());
        assertEquals(10_000, view.amountMinor());
        assertEquals(90_000, view.fromBalanceMinor());
        assertEquals(110_000, view.toBalanceMinor());
        assertEquals(90_000, world.balanceOf("ACC-A"));
        assertEquals(110_000, world.balanceOf("ACC-B"));
        List<LedgerEntry> lines = world.ledgerEntries();
        assertEquals(2, lines.size());
        assertEquals(LedgerEntry.Direction.DEBIT, lines.get(0).direction());
        assertEquals(LedgerEntry.Direction.CREDIT, lines.get(1).direction());
    }

    @Test
    void firstTransferGetsIdOneAndTheClockInstant() {
        TransferView view = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100)).transfer();
        assertEquals("TRF-000001", view.transferId());
        assertEquals("2026-01-02T03:04:05Z", view.createdAt());
        assertEquals("TRF-000002", service.transfer(cmd("plain-key-0002", "ACC-A", "ACC-B", 100)).transfer().transferId());
    }

    @Test
    void replayReturnsTheStoredTransferAndMovesNoMoney() {
        TransferResult first = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        TransferResult replay = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertTrue(replay.replayed());
        assertEquals(first.transfer(), replay.transfer());
        assertEquals(90_000, world.balanceOf("ACC-A"));
        assertEquals(2, world.ledgerEntries().size(), "a replay writes no second pair of lines");
        assertEquals(1, world.transferCount());
    }

    @Test
    void replayStillAnswersAfterTheSourceWasEmptied() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_000));
        assertEquals(0, world.balanceOf("ACC-A"));
        TransferResult replay = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_000));
        assertTrue(replay.replayed(), "the idempotency lookup comes before the funds check");
    }

    @Test
    void sameKeyForAnotherRequestIsRefused() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertCode(RuleViolationException.class, "idempotency_key_reused",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 5_000)));
        assertCode(RuleViolationException.class, "idempotency_key_reused",
                () -> service.transfer(cmd(KEY, "ACC-B", "ACC-A", 10_000)));
        assertEquals(90_000, world.balanceOf("ACC-A"));
    }

    @Test
    void missingKeyIsReportedAsRequired() {
        assertCode(InvalidInputException.class, "idempotency_key_required",
                () -> service.transfer(cmd(null, "ACC-A", "ACC-B", 100)));
    }

    @Test
    void malformedKeysAreRejected() {
        for (String bad : List.of("short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1", "")) {
            assertCode(InvalidInputException.class, "invalid_idempotency_key",
                    () -> service.transfer(cmd(bad, "ACC-A", "ACC-B", 100)));
        }
        assertEquals(0, world.begun, "key problems are reported before any unit of work");
    }

    @Test
    void keyLengthBoundariesAreEightAndSixtyFour() {
        assertFalse(service.transfer(cmd("exactly8", "ACC-A", "ACC-B", 100)).replayed());
        assertFalse(service.transfer(cmd("A.b_c-1".repeat(9) + "x", "ACC-A", "ACC-B", 100)).replayed());
        assertCode(InvalidInputException.class, "invalid_idempotency_key",
                () -> service.transfer(cmd("1234567", "ACC-A", "ACC-B", 100)));
        assertCode(InvalidInputException.class, "invalid_idempotency_key",
                () -> service.transfer(cmd("k".repeat(65), "ACC-A", "ACC-B", 100)));
    }

    @Test
    void amountRangeIsCheckedBeforeAnyAccountLookup() {
        for (long amount : new long[] {0, -1, 100_000_001L, Long.MIN_VALUE}) {
            assertCode(RuleViolationException.class, "invalid_amount",
                    () -> service.transfer(cmd(KEY, "ACC-Z", "ACC-Y", amount)));
        }
        assertEquals(0, world.begun, "no unit of work was opened");
    }

    @Test
    void sameAccountIsCheckedBeforeExistence() {
        assertCode(RuleViolationException.class, "same_account", () -> service.transfer(cmd(KEY, "ACC-Z", "ACC-Z", 100)));
        assertEquals(0, world.begun);
    }

    @Test
    void unknownOrIllFormedAccountsAreNotFound() {
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "ACC-Z", "ACC-B", 100)));
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "ACC-A", "ACC-Z", 100)));
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "bad_id", "ACC-B", 100)));
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "ACC-A", "bad_id", 100)));
        assertEquals(0, world.transferCount());
        assertEquals(100_000, world.balanceOf("ACC-A"));
    }

    @Test
    void insufficientFundsLeavesNothingBehindAndStoresNoKey() {
        assertCode(RuleViolationException.class, "insufficient_funds",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_001)));
        assertEquals(100_000, world.balanceOf("ACC-A"));
        assertEquals(0, world.transferCount());
        assertTrue(world.ledgerEntries().isEmpty());
        assertFalse(service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100)).replayed(),
                "the rejected request stored no key, so it can be used for another request");
    }

    @Test
    void transferOfExactlyTheBalanceSucceeds() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_000));
        service.transfer(cmd("plain-key-0002", "ACC-B", "ACC-A", 200_000));
        assertEquals(200_000, world.balanceOf("ACC-A"));
        assertEquals(0, world.balanceOf("ACC-B"));
    }

    @Test
    void failureAfterDebitRollsBackEverythingAndTheRetrySucceeds() {
        world.fault.arm(FailurePoint.AFTER_DEBIT);
        TransferFailedException failure = assertThrows(TransferFailedException.class,
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000)));
        assertEquals("transfer_failed", failure.code());
        assertInstanceOf(IllegalStateException.class, failure.getCause(), "the cause is kept for the log");
        assertNothingPersisted();
        assertEquals(1, world.rolledBack, "the failure left the unit of work, which undid the writes");

        world.fault.arm(FailurePoint.NONE);
        TransferResult retry = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertFalse(retry.replayed(), "no key was stored by the failed attempt");
        assertEquals(90_000, world.balanceOf("ACC-A"));
    }

    @Test
    void failureAfterCreditRollsBackEverythingAndTheRetrySucceeds() {
        world.fault.arm(FailurePoint.AFTER_CREDIT);
        assertCode(TransferFailedException.class, "transfer_failed",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000)));
        assertNothingPersisted();

        world.fault.arm(FailurePoint.NONE);
        assertFalse(service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000)).replayed());
        assertEquals(110_000, world.balanceOf("ACC-B"));
    }

    @Test
    void faultPointsAreReachedInOrderOnASuccessfulTransfer() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100));
        assertEquals(List.of(FailurePoint.AFTER_DEBIT, FailurePoint.AFTER_CREDIT), world.fault.reached());
    }

    @Test
    void armedFailureDoesNotMaskValidationErrorsAndIsNotReachedByThem() {
        world.fault.arm(FailurePoint.AFTER_DEBIT);
        assertCode(RuleViolationException.class, "invalid_amount", () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 0)));
        assertCode(RuleViolationException.class, "same_account", () -> service.transfer(cmd(KEY, "ACC-A", "ACC-A", 5)));
        assertCode(RuleViolationException.class, "insufficient_funds",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_001)));
        assertCode(NotFoundException.class, "account_not_found", () -> service.transfer(cmd(KEY, "ACC-Z", "ACC-B", 5)));
        assertCode(InvalidInputException.class, "idempotency_key_required",
                () -> service.transfer(cmd(null, "ACC-A", "ACC-B", 5)));
        assertTrue(world.fault.reached().isEmpty(), "no rejected request reached a failure point");
    }

    @Test
    void oneTransferOpensExactlyOneReadWriteUnitOfWork() {
        service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100));
        assertEquals(1, world.begun);
        assertEquals(1, world.committed);
        assertEquals(0, world.rolledBack);
        assertEquals(0, world.readOnlyCalls);
    }

    @Test
    void anyUnexpectedFailureBecomesTransferFailedWithItsCause() {
        AccountRepository broken = new AccountRepository() {
            @Override
            public List<Account> findAll() {
                return List.of();
            }

            @Override
            public Optional<Account> findById(String id) {
                return Optional.empty();
            }

            @Override
            public List<Account> lockForTransfer(String firstId, String secondId) {
                throw new UnsupportedOperationException("the storage is down");
            }

            @Override
            public void save(Account account) {
                throw new UnsupportedOperationException("the storage is down");
            }
        };
        TransferApplicationService failing = new TransferApplicationService(world.domain, world.unitOfWork, broken,
                world.transfers, world.ledger, world.fault, world.clock);
        TransferFailedException failure = assertThrows(TransferFailedException.class,
                () -> failing.transfer(cmd(KEY, "ACC-A", "ACC-B", 100)));
        assertInstanceOf(UnsupportedOperationException.class, failure.getCause());
        assertEquals(1, world.rolledBack);
    }

    @Test
    void loserOfAConcurrentSameKeyRaceIsAnsweredAsAReplay() {
        Transfer winner = new Transfer("TRF-000009", KEY, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 10_000),
                "ACC-A", "ACC-B", 10_000, 90_000, 110_000, "2026-01-01T00:00:00Z");
        world.raceOnNextSave(winner);
        TransferResult result = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000));
        assertTrue(result.replayed(), "the unique-key violation is answered as a replay, never as a 500");
        assertEquals("TRF-000009", result.transfer().transferId());
        assertEquals(2, world.begun, "the failed unit of work, then a fresh one that re-reads the winner");
        assertEquals(1, world.rolledBack);
        assertEquals(100_000, world.balanceOf("ACC-A"), "the loser moved no money");
    }

    @Test
    void loserOfARaceWithAnotherRequestGetsKeyReused() {
        Transfer winner = new Transfer("TRF-000009", KEY, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 5_000),
                "ACC-A", "ACC-B", 5_000, 95_000, 105_000, "2026-01-01T00:00:00Z");
        world.raceOnNextSave(winner);
        assertCode(RuleViolationException.class, "idempotency_key_reused",
                () -> service.transfer(cmd(KEY, "ACC-A", "ACC-B", 10_000)));
    }

    @Test
    void aKeyCommittedWhileTheRequestWaitedForTheLocksIsStillAnsweredAsAReplay() {
        Transfer winner = new Transfer("TRF-000009", KEY, IdempotencyHasher.fingerprint("ACC-A", "ACC-B", 100_000),
                "ACC-A", "ACC-B", 100_000, 0, 200_000, "2026-01-01T00:00:00Z");
        world.duringNextLock(() -> {
            world.tamperAccount(new Account("ACC-A", "Asha Rao", 0, 100_000));
            world.tamperAccount(new Account("ACC-B", "Bala Iyer", 200_000, 100_000));
            world.tamperTransfer(winner);
        });
        TransferResult result = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100_000));
        assertTrue(result.replayed(), "the lookup after the locks wins over insufficient funds of the later state");
        assertEquals("TRF-000009", result.transfer().transferId());
        assertEquals(0, world.balanceOf("ACC-A"), "the second request moved no money");
        assertEquals(1, world.begun, "answered inside the first unit of work, no retry needed");
    }

    @Test
    void getTransferReadsBackTheStoredTransferInAReadOnlyUnitOfWork() {
        TransferView created = service.transfer(cmd(KEY, "ACC-A", "ACC-B", 100)).transfer();
        assertEquals(created, service.get("TRF-000001"));
        assertEquals(1, world.readOnlyCalls);
        assertCode(NotFoundException.class, "transfer_not_found", () -> service.get("TRF-000002"));
        assertCode(NotFoundException.class, "transfer_not_found", () -> service.get("abc"));
        assertCode(NotFoundException.class, "transfer_not_found", () -> service.get(null));
    }

    private void assertNothingPersisted() {
        assertEquals(100_000, world.balanceOf("ACC-A"));
        assertEquals(100_000, world.balanceOf("ACC-B"));
        assertEquals(0, world.transferCount());
        assertTrue(world.ledgerEntries().isEmpty());
    }
}
