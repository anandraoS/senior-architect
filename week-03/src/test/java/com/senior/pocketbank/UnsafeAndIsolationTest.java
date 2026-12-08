package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * The isolation demonstration (JDBC adapter, lab mode on): a deterministic lost update with the flawed
 * {@code UNSAFE_READ_MODIFY_WRITE} strategy at READ COMMITTED, the same pair made correct by REPEATABLE READ / SERIALIZABLE
 * (PostgreSQL aborts the second writer with 40001 and the service retries), and the two isolation probes.
 *
 * <p>Determinism comes from the barrier-released start ({@link Concurrent}) and a 500 ms {@code gapMs} between the read and
 * the write: both transactions have read the same balances long before either one writes, so the overlap does not depend on
 * scheduling luck. Shares the schema {@code pocketbank_test}; no parallel execution.
 */
@Timeout(120)
class UnsafeAndIsolationTest extends AbstractPocketBankTest {

    private static final int GAP_MS = 500;
    private static final String UNSAFE = "UNSAFE_READ_MODIFY_WRITE";

    /** {@code count} transfers A to B of 50000, released together, each with its own key and the given strategy/isolation. */
    private List<Response> overlappingTransfersFromA(int count, String strategy, String isolation) {
        String options = labOptions(strategy, isolation, null, GAP_MS, null);
        List<Callable<Response>> tasks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String key = newKey();
            tasks.add(() -> labTransfer(key, A, B, STANDARD, options));
        }
        List<Response> responses = Concurrent.valuesTogether(tasks);
        awaitPoolIdle();
        return responses;
    }

    private static void assertAllCreated(List<Response> responses) {
        for (Response response : responses) {
            assertEquals(201, response.status(), "every overlapping transfer commits (a lost update is silent): " + response.body());
        }
    }

    // ------------------------------------------------------------------ the lost update

    @Test
    void unsafeReadModifyWriteAtReadCommittedLosesAnUpdateWhenTwoTransfersOverlap() {
        // Proves: the flaw is real: two committed transfers, one debit lost, and the reconciliation says so.
        assertAllCreated(overlappingTransfersFromA(2, UNSAFE, "READ_COMMITTED"));
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        boolean totalOk = JsonText.boolField(top, "totalOk");
        boolean anyAccountBroken = JsonText.arrayObjects(body, "accounts").stream()
                .anyMatch(account -> !JsonText.boolField(account, "ok"));
        assertTrue(!totalOk || anyAccountBroken,
                "INV-TOTAL or INV-LEDGER must be broken by the lost update: " + body);
        assertFalse(JsonText.boolField(top, "ok"), "the overall reconciliation must report the damage: " + body);
    }

    @Test
    void lostUpdateShowsAsBalanceDifferingFromTheLedgerOfTheSourceAccount() {
        // Proves: INV-LEDGER pinpoints the account: two debits in the ledger, but the balance fell only once.
        assertAllCreated(overlappingTransfersFromA(2, UNSAFE, "READ_COMMITTED"));
        String source = accountRecon(reconciliation().body(), A);
        assertEquals(2 * STANDARD, JsonText.longField(source, "debitsMinor"), "the ledger holds both debits: " + source);
        assertEquals(OPENING - 2 * STANDARD, JsonText.longField(source, "expectedMinor"), "ledger-derived balance: " + source);
        assertEquals(OPENING - STANDARD, JsonText.longField(source, "balanceMinor"), "but the balance lost one update: " + source);
        assertFalse(JsonText.boolField(source, "ok"), "INV-LEDGER broken for ACC-A: " + source);
    }

    @Test
    void fourOverlappingUnsafeTransfersLoseMoreThanOneUpdate() {
        // Proves: the loss scales with the overlap: four committed transfers leave the balance above the correct 800000.
        assertAllCreated(overlappingTransfersFromA(4, UNSAFE, "READ_COMMITTED"));
        long balance = balance(A);
        assertTrue(balance > OPENING - 4 * STANDARD, "ACC-A must hold more than the correct 800000 (lost updates): " + balance);
        String top = JsonText.withoutArray(reconciliation().body(), "accounts");
        assertFalse(JsonText.boolField(top, "ok"), "reconciliation must be broken: " + top);
    }

    @Test
    void conditionalUpdateAtReadCommittedLosesNothingForTheSameOverlappingPair() {
        // Proves: the control: same load and gap, correct strategy: the row lock serialises the writers, no update is lost.
        assertAllCreated(overlappingTransfersFromA(2, "CONDITIONAL_UPDATE", "READ_COMMITTED"));
        assertEquals(OPENING - 2 * STANDARD, balance(A), "both debits applied");
        assertEquals(OPENING + 2 * STANDARD, balance(B), "both credits applied");
        assertReconciled("after the correct strategy under the same overlap", 2 * OPENING);
    }

    // ------------------------------------------------------------------ higher isolation makes the unsafe pair correct

    private void assertUnsafePairEndsConsistentAt(String isolation) {
        List<Response> responses = overlappingTransfersFromA(2, UNSAFE, isolation);
        assertAllCreated(responses);
        int maxAttempts = 0;
        for (Response response : responses) {
            maxAttempts = Math.max(maxAttempts, JsonText.intField(response.body(), "attempts"));
        }
        int serializationFailures = counter("serializationFailures");
        assertTrue(maxAttempts >= 2 || serializationFailures > 0,
                isolation + ": the second writer must be aborted with 40001 and retried (attempts " + maxAttempts
                        + ", serializationFailures " + serializationFailures + ")");
        assertEquals(OPENING - 2 * STANDARD, balance(A), isolation + ": both debits applied after the retry");
        assertEquals(OPENING + 2 * STANDARD, balance(B), isolation + ": both credits applied after the retry");
        assertReconciled("after the unsafe pair at " + isolation, 2 * OPENING);
    }

    @Test
    void theSameUnsafePairAtRepeatableReadIsRetriedAndEndsConsistent() {
        // Proves: REPEATABLE READ aborts the second writer (40001); the retry reads fresh data and the total is preserved.
        assertUnsafePairEndsConsistentAt("REPEATABLE_READ");
    }

    @Test
    void theSameUnsafePairAtSerializableIsRetriedAndEndsConsistent() {
        // Proves: SERIALIZABLE also aborts the conflicting writer; after the retry INV-TOTAL and INV-LEDGER hold.
        assertUnsafePairEndsConsistentAt("SERIALIZABLE");
    }

    // ------------------------------------------------------------------ isolation probes

    private Response probe(String scenario, String isolation) {
        Response response = http.get("/lab/isolation-probe?scenario=" + scenario + "&isolation=" + isolation);
        assertEquals(200, response.status(), scenario + " at " + isolation + " -> " + response.body());
        assertEquals(scenario, JsonText.stringField(response.body(), "scenario"), response.body());
        assertEquals(isolation, JsonText.stringField(response.body(), "isolation"), response.body());
        assertTrue(response.bodyContains("\"observations\":{"), "observations object present: " + response.body());
        return response;
    }

    @Test
    void nonRepeatableReadIsObservedAtReadCommitted() {
        // Proves: READ COMMITTED lets a second read in the same transaction see another transaction's commit.
        Response response = probe("non-repeatable-read", "READ_COMMITTED");
        assertTrue(JsonText.boolField(response.body(), "anomalyObserved"), response.body());
        assertTrue(response.bodyContains("\"secondTransaction\":\"committed\""), response.body());
    }

    @Test
    void nonRepeatableReadIsPreventedAtRepeatableRead() {
        // Proves: REPEATABLE READ gives the transaction one snapshot, so both reads agree.
        Response response = probe("non-repeatable-read", "REPEATABLE_READ");
        assertFalse(JsonText.boolField(response.body(), "anomalyObserved"), response.body());
    }

    @Test
    void nonRepeatableReadIsPreventedAtSerializable() {
        // Proves: SERIALIZABLE is at least as strong as REPEATABLE READ for this anomaly.
        Response response = probe("non-repeatable-read", "SERIALIZABLE");
        assertFalse(JsonText.boolField(response.body(), "anomalyObserved"), response.body());
    }

    @Test
    void writeSkewHappensAtRepeatableReadAndBothTransactionsCommit() {
        // Proves: snapshot isolation does not prevent write skew: the joint balance goes below zero.
        Response response = probe("write-skew", "REPEATABLE_READ");
        assertTrue(JsonText.boolField(response.body(), "anomalyObserved"), response.body());
        assertTrue(response.bodyContains("\"secondTransaction\":\"committed\""), response.body());
    }

    @Test
    void writeSkewHappensAtReadCommitted() {
        // Proves: READ COMMITTED does not prevent write skew either.
        Response response = probe("write-skew", "READ_COMMITTED");
        assertTrue(JsonText.boolField(response.body(), "anomalyObserved"), response.body());
    }

    @Test
    void writeSkewIsPreventedAtSerializableBecauseOneTransactionAbortsWith40001() {
        // Proves: SERIALIZABLE detects the dangerous structure: the second transaction is aborted and the rule holds.
        Response response = probe("write-skew", "SERIALIZABLE");
        assertFalse(JsonText.boolField(response.body(), "anomalyObserved"), response.body());
        assertTrue(response.bodyContains("\"secondTransaction\":\"aborted_40001\""), response.body());
    }

    @Test
    void invalidProbeParametersGive400() {
        // Proves: unknown scenario/isolation, an empty or blank isolation, a lowercase isolation name and missing parameters are
        // client errors (an empty value must not silently fall back to a default isolation level).
        for (String query : List.of(
                "scenario=bogus&isolation=READ_COMMITTED",
                "scenario=write-skew&isolation=bogus",
                "scenario=write-skew&isolation=READ_UNCOMMITTED",
                "scenario=non-repeatable-read&isolation=",
                "scenario=non-repeatable-read&isolation=%20",
                "scenario=non-repeatable-read&isolation=read_committed",
                "")) {
            Response response = http.get("/lab/isolation-probe" + (query.isEmpty() ? "" : "?" + query));
            assertErrorShape(response, 400, "invalid_request");
        }
    }
}
