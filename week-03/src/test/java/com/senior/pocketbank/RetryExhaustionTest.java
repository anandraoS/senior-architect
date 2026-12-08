package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.Concurrent;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * Retry exhaustion: with {@code pocketbank.retry.max-attempts=1} the service never retries, so a deadlock or serialization
 * victim surfaces as 503 {@code try_again} with {@code Retry-After: 1}; the money of that request did NOT move and the same
 * Idempotency-Key succeeds afterwards. Own application context (different retry settings), closed after the class. The
 * deadlock case relies on the server's {@code deadlock_timeout} (500 ms in the Compose file, 1 s by default).
 * Shares the schema {@code pocketbank_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPocketBankTest.ADMIN_TOKEN_PROPERTY,
            AbstractPocketBankTest.LAB_ENABLED,
            "pocketbank.persistence=jdbc",
            "pocketbank.retry.max-attempts=1",
            "pocketbank.retry.base-backoff-ms=1"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class RetryExhaustionTest extends AbstractPocketBankTest {

    private static int indexOfStatus(List<Response> responses, int status) {
        for (int i = 0; i < responses.size(); i++) {
            if (responses.get(i).status() == status) {
                return i;
            }
        }
        throw new AssertionError("no response with status " + status);
    }

    @Test
    void aDeadlockVictimGets503TryAgainWithRetryAfterAndNothingMovedForThatRequest() {
        // Proves: exhausted retries map to 503 try_again + Retry-After: 1, the failed request moved no money, the same key then works.
        String keyForward = newKey();
        String keyBack = newKey();
        // 500 ms gap: longer than any realistic start skew of the two threads, so both take their first lock before either
        // asks for its second; far below lock_timeout (3 s) and the 5 s transaction timeout, and the deadlock is detected
        // after deadlock_timeout (500 ms in Compose, 1 s by default).
        String options = labOptions("CONDITIONAL_UPDATE", null, "REQUEST", 500, null);
        List<Callable<Response>> tasks = new ArrayList<>();
        tasks.add(() -> labTransfer(keyForward, A, B, STANDARD, options));
        tasks.add(() -> labTransfer(keyBack, B, A, STANDARD, options));
        List<Response> responses = Concurrent.valuesTogether(tasks);
        awaitPoolIdle();

        assertEquals(1, countStatus(responses, 201), "exactly one transfer survives the deadlock: " + responses);
        assertEquals(1, countStatus(responses, 503), "exactly one transfer is the victim: " + responses);
        int victim = indexOfStatus(responses, 503);
        Response refused = responses.get(victim);
        assertTrue(refused.bodyContains("\"error\":\"try_again\""), "error code try_again: " + refused.body());
        assertEquals("1", refused.header("Retry-After"), "Retry-After: 1 tells the client when to retry");
        assertTrue(counter("deadlocks") >= 1, "the deadlock was detected");
        assertTrue(counter("exhausted") >= 1, "the exhausted counter records the refusal");

        // Nothing moved for the victim: only the survivor's direction is applied (victim index 0 is A to B).
        long expectedA = victim == 0 ? OPENING + STANDARD : OPENING - STANDARD;
        long expectedB = victim == 0 ? OPENING - STANDARD : OPENING + STANDARD;
        assertEquals(expectedA, balance(A), "only the surviving transfer moved ACC-A");
        assertEquals(expectedB, balance(B), "only the surviving transfer moved ACC-B");
        assertEquals(2L, ledgerEntryCount(), "only the survivor's two ledger entries exist");
        assertReconciled("after the exhausted retry", 2 * OPENING);

        // The client retries with the same key; without the competitor there is no deadlock any more (default lock order ID).
        Response retry = victim == 0 ? transfer(keyForward, A, B, STANDARD) : transfer(keyBack, B, A, STANDARD);
        assertEquals(201, retry.status(), "the same key succeeds afterwards: " + retry.body());
        assertTrue(retry.bodyContains("\"replayed\":false"), "the refused request had not been committed: " + retry.body());
        assertEquals(OPENING, balance(A), "both transfers are now applied and net out");
        assertEquals(OPENING, balance(B), "both transfers are now applied and net out");
        assertReconciled("after the retry with the same key", 2 * OPENING);
    }

    @Test
    void aSerializationVictimGets503TryAgainAndTheSameKeyThenSucceeds() {
        // Proves: with one attempt a 40001 abort is refused as try_again; the retry with the same key makes the unsafe pair correct.
        String keyOne = newKey();
        String keyTwo = newKey();
        String options = labOptions("UNSAFE_READ_MODIFY_WRITE", "REPEATABLE_READ", null, 500, null);
        List<Callable<Response>> tasks = new ArrayList<>();
        tasks.add(() -> labTransfer(keyOne, A, B, STANDARD, options));
        tasks.add(() -> labTransfer(keyTwo, A, B, STANDARD, options));
        List<Response> responses = Concurrent.valuesTogether(tasks);
        awaitPoolIdle();

        assertEquals(1, countStatus(responses, 201), "the first writer commits: " + responses);
        assertEquals(1, countStatus(responses, 503), "the second writer is aborted with 40001 and refused: " + responses);
        int victim = indexOfStatus(responses, 503);
        assertTrue(responses.get(victim).bodyContains("\"error\":\"try_again\""), responses.get(victim).body());
        assertEquals("1", responses.get(victim).header("Retry-After"), "Retry-After: 1");
        assertEquals(1, counter("serializationFailures"), "one serialization failure was counted");
        assertEquals(OPENING - STANDARD, balance(A), "only the committed transfer moved money");
        assertReconciled("after the serialization abort", 2 * OPENING);

        Response retry = transfer(victim == 0 ? keyOne : keyTwo, A, B, STANDARD);
        assertEquals(201, retry.status(), "the same key succeeds afterwards: " + retry.body());
        assertEquals(OPENING - 2 * STANDARD, balance(A), "both transfers applied exactly once");
        assertEquals(OPENING + 2 * STANDARD, balance(B), "both transfers applied exactly once");
        assertReconciled("after the retry of the serialization victim", 2 * OPENING);
    }

    @Test
    void anUncontendedTransferStillSucceedsOnTheOnlyAttempt() {
        // Proves: max-attempts=1 does not break the happy path: attempt 1 succeeds, no retry, nothing exhausted.
        Response response = transfer(newKey(), A, B, STANDARD);
        assertEquals(201, response.status(), response.body());
        assertEquals(1, JsonText.intField(response.body(), "attempts"), response.body());
        assertEquals(0, counter("retries"), "no retry configured, none happened");
        assertEquals(0, counter("exhausted"), "nothing exhausted");
    }
}
