package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.Concurrent;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * Deadlocks, lock order and the retry accounting (JDBC adapter, lab mode on).
 *
 * <p>The deadlock tests rely on the server setting {@code deadlock_timeout}: the Compose file starts PostgreSQL with
 * {@code -c deadlock_timeout=500ms}; with the PostgreSQL default of 1 s the same tests still pass, only slower (the victim is
 * chosen after that wait). The request deadlines (30 s) and the retry policy (5 attempts) leave ample room either way.
 * Shares the schema {@code pocketbank_test}; no parallel execution.
 */
@Timeout(120)
class DeadlockAndRetryTest extends AbstractPocketBankTest {

    /**
     * Pause between the two writes of a lab transfer. Both requests must take their first lock before either takes its second
     * one, so the gap must be longer than the start skew of the two threads (a loaded machine can add well over 200 ms);
     * 500 ms leaves that margin. It stays far below the lock timeout (3 s) and the transaction timeout (5 s), and the
     * deadlock is detected after {@code deadlock_timeout} (500 ms in Compose, 1 s by default).
     */
    private static final int GAP_MS = 500;

    /** A to B and B to A released together with the given strategy and lock order and a 500 ms gap between the two writes. */
    private List<Response> oppositePair(String strategy, String lockOrder) {
        String options = labOptions(strategy, null, lockOrder, GAP_MS, null);
        List<Callable<Response>> tasks = new ArrayList<>();
        String keyForward = newKey();
        String keyBack = newKey();
        tasks.add(() -> labTransfer(keyForward, A, B, STANDARD, options));
        tasks.add(() -> labTransfer(keyBack, B, A, STANDARD, options));
        List<Response> responses = Concurrent.valuesTogether(tasks);
        awaitPoolIdle();
        return responses;
    }

    private static void assertBothSucceeded(List<Response> responses) {
        for (Response response : responses) {
            assertTrue(response.status() == 201 || response.status() == 200,
                    "both transfers must finally succeed (201, or 200 for a replay): " + response.status() + " " + response.body());
        }
    }

    private void assertPairNettedOut(String when) {
        assertEquals(OPENING, balance(A), "one transfer each way nets out for ACC-A " + when);
        assertEquals(OPENING, balance(B), "one transfer each way nets out for ACC-B " + when);
        assertReconciled(when, 2 * OPENING);
    }

    @Test
    void oppositeDirectionsWithRequestLockOrderDeadlockAndBothFinallyCommit() {
        // Proves: lock order REQUEST + gap deadlocks (40P01), the victim is retried, both transfers commit, nothing is lost.
        List<Response> responses = oppositePair("CONDITIONAL_UPDATE", "REQUEST");
        assertBothSucceeded(responses);
        assertTrue(counter("deadlocks") >= 1, "PostgreSQL must have detected at least one deadlock (needs deadlock_timeout)");
        assertTrue(counter("retries") >= 1, "the deadlock victim must have been retried");
        assertPairNettedOut("after the deadlock and its retry");
    }

    @Test
    void theDeadlockVictimNeededMoreThanOneAttempt() {
        // Proves: the retry is visible to the client: one of the two responses reports attempts of at least 2.
        List<Response> responses = oppositePair("CONDITIONAL_UPDATE", "REQUEST");
        assertBothSucceeded(responses);
        int maxAttempts = 0;
        for (Response response : responses) {
            maxAttempts = Math.max(maxAttempts, JsonText.intField(response.body(), "attempts"));
        }
        assertTrue(maxAttempts >= 2, "the victim's response must show attempts >= 2, got " + maxAttempts);
    }

    @Test
    void pessimisticWithRequestLockOrderAlsoDeadlocksAndRecovers() {
        // Proves: the deadlock is about lock order, not about the strategy: two FOR UPDATE statements in request order deadlock too.
        List<Response> responses = oppositePair("PESSIMISTIC", "REQUEST");
        assertBothSucceeded(responses);
        assertTrue(counter("deadlocks") >= 1, "PESSIMISTIC with lockOrder REQUEST must deadlock for opposite directions");
        assertPairNettedOut("after the pessimistic deadlock and its retry");
    }

    @Test
    void lockOrderIdNeverDeadlocksForTheSameOppositePair() {
        // Proves: the fix: always locking the smaller id first removes the cycle: no deadlock and no retry at all.
        List<Response> responses = oppositePair("CONDITIONAL_UPDATE", "ID");
        assertBothSucceeded(responses);
        assertEquals(0, counter("deadlocks"), "lock order ID must never deadlock");
        assertEquals(0, counter("retries"), "without a deadlock nothing needs a retry");
        for (Response response : responses) {
            assertEquals(1, JsonText.intField(response.body(), "attempts"), "first attempt succeeds: " + response.body());
        }
        assertPairNettedOut("after the ordered pair");
    }

    @Test
    void pessimisticWithLockOrderIdNeverDeadlocksEither() {
        // Proves: the single ordered SELECT ... FOR UPDATE takes both locks in id order, so opposite directions cannot deadlock.
        List<Response> responses = oppositePair("PESSIMISTIC", "ID");
        assertBothSucceeded(responses);
        assertEquals(0, counter("deadlocks"), "PESSIMISTIC with lock order ID must never deadlock");
        assertPairNettedOut("after the ordered pessimistic pair");
    }

    @Test
    void optimisticConflictsAreCountedAndTheTotalIsPreserved() {
        // Proves: two optimistic transfers from the same source: each commits or is refused with 503, none can lose money.
        String options = labOptions("OPTIMISTIC", null, null, GAP_MS, null);
        List<Callable<Response>> tasks = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            String key = newKey();
            tasks.add(() -> labTransfer(key, A, B, STANDARD, options));
        }
        List<Response> responses = Concurrent.valuesTogether(tasks);
        awaitPoolIdle();
        int committed = 0;
        for (Response response : responses) {
            assertTrue(response.status() == 201 || response.status() == 503,
                    "201, or 503 try_again if the retries ran out: " + response.status() + " " + response.body());
            if (response.status() == 201) {
                committed++;
            }
        }
        assertEquals(2, committed + countStatus(responses, 503), "the pair ended as committed or refused, nothing else");
        assertTrue(committed >= 1, "at least one optimistic transfer commits");
        assertEquals(OPENING - committed * STANDARD, balance(A), "INV-LEDGER: balance follows the committed debits");
        assertReconciled("after the optimistic pair", 2 * OPENING);
    }

    @Test
    void anUncontendedTransferNeedsNoRetryAndIsCountedAsCommitted() {
        // Proves: counters on the happy path: one attempt, one commit, nothing else.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        assertEquals(1, counter("attempts"), "one attempt");
        assertEquals(1, counter("committed"), "one commit");
        assertEquals(0, counter("retries"), "no retry");
        assertEquals(0, counter("deadlocks"), "no deadlock");
        assertEquals(0, counter("exhausted"), "no exhausted retry loop");
    }

    @Test
    void aReplayIsCountedAsReplayedAndNotAsCommitted() {
        // Proves: counters distinguish an execution from a replay (INV-ONCE is visible in the metrics).
        String key = newKey();
        assertEquals(201, transfer(key, A, B, STANDARD).status());
        assertEquals(200, transfer(key, A, B, STANDARD).status());
        assertEquals(1, counter("committed"), "only the first call committed");
        assertEquals(1, counter("replayed"), "the second call was a replay");
    }

    @Test
    void anInjectedFailureIsNotRetried() {
        // Proves: only RetryableTransferException is retried: an injected failure fails at once and is counted.
        Response response = labTransfer(newKey(), A, B, STANDARD, labOptions(null, null, null, null, "AFTER_DEBIT"));
        assertEquals(500, response.status(), response.body());
        assertEquals(0, counter("retries"), "a business or injected failure must not be retried");
        assertEquals(1, counter("injectedFailures"), "the injected failure is counted once");
        assertEquals(0, counter("committed"), "nothing committed");
    }

    @Test
    void insufficientFundsIsNotRetried() {
        // Proves: a business error is final: counted as insufficientFunds, never retried.
        Response response = transfer(newKey(), A, B, OPENING + 1);
        assertEquals(422, response.status(), response.body());
        assertEquals(0, counter("retries"), "a business failure must not be retried");
        assertEquals(1, counter("insufficientFunds"), "the refusal is counted once");
    }
}
