package com.senior.pocketbank.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.Direction;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;

/**
 * Plain test of the transfer interactor (no Spring, no database, no adapter): the real {@link TransferMoneyInteractor}
 * runs against the hand-written {@link FakeBank} and reports to a {@link RecordingTransferOutput}. This is what Clean
 * Architecture buys: the whole transfer rule set, including rollback, is checked in milliseconds with plain JUnit.
 */
class TransferMoneyInteractorPlainTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00.789Z");
    private static final String KEY = "key-0001-ok";

    private final FakeBank bank = new FakeBank();
    private final ScriptedFaultPoint faults = new ScriptedFaultPoint();
    private final TransferMoneyInteractor interactor = new TransferMoneyInteractor(
            bank.accounts(), bank.transfers(), bank.ledger(), bank.transactions(), faults, Clock.fixed(NOW, ZoneOffset.UTC));

    private RecordingTransferOutput run(String key, String from, String to, long amount) {
        RecordingTransferOutput output = new RecordingTransferOutput();
        interactor.execute(new TransferRequest(key, from, to, amount), output);
        return output;
    }

    private static void assertSingleCall(String expected, RecordingTransferOutput output) {
        assertEquals(List.of(expected), output.calls(), "the interactor must deliver exactly one result");
    }

    private void assertUntouched() {
        assertEquals(100_000L, bank.balanceOf("ACC-A"));
        assertEquals(100_000L, bank.balanceOf("ACC-B"));
        assertEquals(0, bank.transferCount());
        assertEquals(0, bank.ledgerCount());
    }

    @Test
    void standardTransferMovesMoneyAndPresentsSuccess() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("success", output);
        assertEquals(90_000L, bank.balanceOf("ACC-A"));
        assertEquals(110_000L, bank.balanceOf("ACC-B"));
        assertEquals(1, bank.transferCount());
    }

    @Test
    void successResponseCarriesTheStoredFields() {
        TransferResponse response = run(KEY, "ACC-A", "ACC-B", 10_000).response();
        assertEquals("TRF-000001", response.transferId());
        assertEquals("ACC-A", response.fromAccount());
        assertEquals("ACC-B", response.toAccount());
        assertEquals(10_000L, response.amountMinor());
        assertEquals(90_000L, response.fromBalanceMinor());
        assertEquals(110_000L, response.toBalanceMinor());
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), response.createdAt(), "the time is truncated to seconds");
    }

    @Test
    void ledgerGetsOneDebitAndOneCreditWithBalancesAfter() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        List<LedgerEntry> debit = bank.ledger().findByAccount("ACC-A");
        List<LedgerEntry> credit = bank.ledger().findByAccount("ACC-B");
        assertEquals(1, debit.size());
        assertEquals(1, credit.size());
        assertEquals(Direction.DEBIT, debit.get(0).direction());
        assertEquals(90_000L, debit.get(0).balanceAfterMinor());
        assertEquals(Direction.CREDIT, credit.get(0).direction());
        assertEquals(110_000L, credit.get(0).balanceAfterMinor());
        assertEquals("TRF-000001", debit.get(0).transferId());
    }

    @Test
    void transferOfExactlyTheBalanceSucceeds() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 100_000);
        assertSingleCall("success", output);
        assertEquals(0L, bank.balanceOf("ACC-A"));
        assertEquals(200_000L, bank.balanceOf("ACC-B"));
    }

    @Test
    void replayPresentsReplayAndMovesNoMoney() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        RecordingTransferOutput replay = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("replay", replay);
        assertEquals(90_000L, bank.balanceOf("ACC-A"));
        assertEquals(110_000L, bank.balanceOf("ACC-B"));
        assertEquals(1, bank.transferCount());
        assertEquals(2, bank.ledgerCount());
    }

    @Test
    void replayAnswersWithTheStoredResponse() {
        TransferResponse first = run(KEY, "ACC-A", "ACC-B", 10_000).response();
        TransferResponse replay = run(KEY, "ACC-A", "ACC-B", 10_000).response();
        assertEquals(first, replay);
    }

    @Test
    void replayWinsOverInsufficientFundsOfTheLaterState() {
        run(KEY, "ACC-A", "ACC-B", 100_000);
        RecordingTransferOutput replay = run(KEY, "ACC-A", "ACC-B", 100_000);
        assertSingleCall("replay", replay);
        assertEquals(0L, bank.balanceOf("ACC-A"));
    }

    @Test
    void keyReusedWithAnotherAmountIsRefused() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 5_000);
        assertSingleCall("failure", output);
        assertEquals(FailureKind.IDEMPOTENCY_KEY_REUSED, output.failureKind());
        assertEquals(90_000L, bank.balanceOf("ACC-A"));
    }

    @Test
    void keyReusedInTheOtherDirectionIsRefused() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        RecordingTransferOutput output = run(KEY, "ACC-B", "ACC-A", 10_000);
        assertEquals(FailureKind.IDEMPOTENCY_KEY_REUSED, output.failureKind());
    }

    @Test
    void keyReuseIsJudgedBeforeAccountExistence() {
        run(KEY, "ACC-A", "ACC-B", 10_000);
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-Z", 10_000);
        assertEquals(FailureKind.IDEMPOTENCY_KEY_REUSED, output.failureKind());
    }

    @Test
    void insufficientFundsLeavesNothingBehindAndStoresNoKey() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 100_001);
        assertSingleCall("failure", output);
        assertEquals(FailureKind.INSUFFICIENT_FUNDS, output.failureKind());
        assertUntouched();
        assertSingleCall("success", run(KEY, "ACC-A", "ACC-B", 100), "a rejected request stores no key");
    }

    private static void assertSingleCall(String expected, RecordingTransferOutput output, String message) {
        assertEquals(List.of(expected), output.calls(), message);
    }

    @Test
    void unknownSourceAccountIsRefused() {
        RecordingTransferOutput output = run(KEY, "ACC-Z", "ACC-B", 100);
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, output.failureKind());
        assertUntouched();
    }

    @Test
    void unknownDestinationAccountIsRefused() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-Z", 100);
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, output.failureKind());
        assertUntouched();
    }

    @Test
    void idsThatCannotExistAreSimplyNotFound() {
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, run(KEY, "bad_id", "ACC-B", 100).failureKind());
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, run("key-0002-ok", "ACC-A", "bad id", 100).failureKind());
    }

    @Test
    void existenceIsJudgedBeforeFunds() {
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-Z", 100_000_000);
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, output.failureKind());
    }

    @Test
    void amountBelowOneIsInvalid() {
        for (long amount : new long[] {0L, -1L, Long.MIN_VALUE}) {
            assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-A", "ACC-B", amount).failureKind(), "amount " + amount);
        }
        assertUntouched();
    }

    @Test
    void amountAboveTheMaximumIsInvalidAndTheMaximumPassesTheRangeCheck() {
        assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-A", "ACC-B", 100_000_001L).failureKind());
        assertEquals(FailureKind.INSUFFICIENT_FUNDS, run(KEY, "ACC-A", "ACC-B", 100_000_000L).failureKind());
    }

    @Test
    void sameAccountIsRefused() {
        assertEquals(FailureKind.SAME_ACCOUNT, run(KEY, "ACC-A", "ACC-A", 100).failureKind());
        assertUntouched();
    }

    @Test
    void invalidIdempotencyKeyIsRefused() {
        for (String key : new String[] {"short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1", ""}) {
            assertEquals(FailureKind.INVALID_IDEMPOTENCY_KEY, run(key, "ACC-A", "ACC-B", 100).failureKind(), "key '" + key + "'");
        }
        assertUntouched();
    }

    @Test
    void keyLengthsEightAndSixtyFourAreAccepted() {
        assertSingleCall("success", run("exactly8", "ACC-A", "ACC-B", 100));
        assertSingleCall("success", run("k".repeat(64), "ACC-A", "ACC-B", 100));
    }

    @Test
    void checksRunInTheContractOrder() {
        assertEquals(FailureKind.INVALID_IDEMPOTENCY_KEY, run("x", "ACC-A", "ACC-B", 0).failureKind(), "key before amount");
        assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-A", "ACC-A", 0).failureKind(), "amount before same account");
        assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-Z", "ACC-B", 0).failureKind(), "amount before existence");
        assertEquals(FailureKind.SAME_ACCOUNT, run(KEY, "ACC-Z", "ACC-Z", 100).failureKind(), "same account before existence");
    }

    @Test
    void validationFailuresDoNotEvenStartAUnitOfWork() {
        run("x", "ACC-A", "ACC-B", 100);
        run(KEY, "ACC-A", "ACC-B", 0);
        run(KEY, "ACC-A", "ACC-A", 100);
        assertEquals(0, bank.unitsStarted());
    }

    @Test
    void faultAfterDebitRollsEverythingBack() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("failure", output);
        assertEquals(FailureKind.TRANSFER_FAILED, output.failureKind());
        assertUntouched();
        assertEquals(1, bank.unitsRolledBack());
    }

    @Test
    void faultAfterCreditRollsEverythingBackIncludingTheLedger() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        RecordingTransferOutput output = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertEquals(FailureKind.TRANSFER_FAILED, output.failureKind());
        assertUntouched();
        assertEquals(1, bank.unitsRolledBack());
    }

    @Test
    void failureCarriesTheOriginalCauseForTheLog() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        TransferFailure failure = run(KEY, "ACC-A", "ACC-B", 10_000).failure();
        assertInstanceOf(IllegalStateException.class, failure.cause());
        assertTrue(failure.cause().getMessage().contains("AFTER_DEBIT"));
    }

    @Test
    void retryOfTheSameKeyAfterTheRollbackSucceedsAndNumbersFromOne() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        run(KEY, "ACC-A", "ACC-B", 10_000);
        faults.arm(FailurePoint.NONE);
        RecordingTransferOutput retry = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("success", retry);
        assertEquals("TRF-000001", retry.response().transferId(), "the rolled-back number is issued again by the fake");
        assertEquals(90_000L, bank.balanceOf("ACC-A"));
    }

    @Test
    void armedFaultDoesNotMaskBusinessFailures() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertEquals(FailureKind.INSUFFICIENT_FUNDS, run(KEY, "ACC-A", "ACC-B", 100_001).failureKind());
        assertEquals(FailureKind.ACCOUNT_NOT_FOUND, run(KEY, "ACC-Z", "ACC-B", 100).failureKind());
        assertEquals(FailureKind.INVALID_AMOUNT, run(KEY, "ACC-A", "ACC-B", 0).failureKind());
        assertEquals(0, faults.reachedCount(), "no point is reached before the rules passed");
    }

    @Test
    void unexpectedStorageErrorBecomesTransferFailedAfterRollback() {
        TransferGateway real = bank.transfers();
        TransferGateway broken = new TransferGateway() {
            @Override
            public Optional<TransferRecord> findByIdempotencyKey(String key) {
                return real.findByIdempotencyKey(key);
            }

            @Override
            public Optional<TransferRecord> findById(String id) {
                return real.findById(id);
            }

            @Override
            public String nextId() {
                return real.nextId();
            }

            @Override
            public void insert(TransferRecord transfer) {
                throw new IllegalStateException("storage exploded");
            }

            @Override
            public long countTransfers() {
                return real.countTransfers();
            }
        };
        TransferMoneyInteractor failing = new TransferMoneyInteractor(
                bank.accounts(), broken, bank.ledger(), bank.transactions(), faults, Clock.fixed(NOW, ZoneOffset.UTC));
        RecordingTransferOutput output = new RecordingTransferOutput();
        failing.execute(new TransferRequest(KEY, "ACC-A", "ACC-B", 10_000), output);
        assertEquals(FailureKind.TRANSFER_FAILED, output.failureKind());
        assertUntouched();
    }

    @Test
    void duplicateKeyRaceIsAnsweredAsAReplayNotAnError() {
        TransferResponse first = run(KEY, "ACC-A", "ACC-B", 10_000).response();
        // The next lookup does not see the stored key (a concurrent request committed in between), so the insert collides.
        bank.staleIdempotencyLookupOnce();
        RecordingTransferOutput second = run(KEY, "ACC-A", "ACC-B", 10_000);
        assertSingleCall("replay", second);
        assertEquals(first, second.response());
        assertEquals(90_000L, bank.balanceOf("ACC-A"), "the colliding attempt was rolled back, money moved once");
        assertEquals(1, bank.transferCount());
        assertEquals(1, bank.unitsRolledBack());
    }
}
