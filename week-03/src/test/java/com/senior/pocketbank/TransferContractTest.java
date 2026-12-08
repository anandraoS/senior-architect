package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.Concurrent;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * The external behaviour contract of the transfer API (brief sections 3, 4 and 9), written once and run against every
 * persistence adapter: the concrete subclasses choose the adapter (property {@code pocketbank.persistence}) and say which
 * strategies it supports. Everything here goes through HTTP only (no direct SQL), so the same assertions are valid for
 * PostgreSQL through JDBC, PostgreSQL through JPA and the MongoDB variant.
 *
 * <p>Shares the schema {@code pocketbank_test} with every other class; no parallel execution.
 */
@Timeout(180)
public abstract class TransferContractTest extends AbstractPocketBankTest {

    private static final Pattern UUID_TEXT =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    /** The value of {@code pocketbank.persistence} the subclass runs with, as reported by GET /admin/stats. */
    protected abstract String persistenceName();

    /** The strategies the adapter supports; every other strategy must answer 400 {@code unsupported_option}. */
    protected abstract Set<Strategy> supportedStrategies();

    /**
     * True when an adapter may legitimately refuse a request under heavy contention with 503 (transient retry labels
     * exhausted). The PostgreSQL adapters must never do that for the correct strategies, so the default is false.
     */
    protected boolean tolerateTransientRefusals() {
        return false;
    }

    /** The isolation value a lab response echoes when {@code requested} was sent. */
    protected String isolationEcho(String requested) {
        return requested;
    }

    private Set<Strategy> unsupportedStrategies() {
        Set<Strategy> unsupported = EnumSet.allOf(Strategy.class);
        unsupported.removeAll(supportedStrategies());
        return unsupported;
    }

    // ------------------------------------------------------------------ the happy path

    @Test
    void healthyTransferMovesMoneyAndReturnsTheCreatedShape() {
        // Proves: the standard INR 500.00 transfer answers 201 with the documented fields and moves exactly 50000 minor units.
        Response response = transfer(newKey(), A, B, STANDARD);
        assertEquals(201, response.status(), response.body());
        assertTrue(response.bodyContains("\"replayed\":false"), "a first execution is not a replay: " + response.body());
        assertEquals(1, JsonText.intField(response.body(), "attempts"), "an uncontended transfer needs one attempt");
        assertEquals(STANDARD, JsonText.longField(response.body(), "amountMinor"), response.body());
        assertEquals(A, JsonText.stringField(response.body(), "from"), response.body());
        assertEquals(B, JsonText.stringField(response.body(), "to"), response.body());
        assertEquals(950_000L, JsonText.longField(response.body(), "fromBalanceMinor"), "debited balance in the response");
        assertEquals(1_050_000L, JsonText.longField(response.body(), "toBalanceMinor"), "credited balance in the response");
        assertTrue(UUID_TEXT.matcher(JsonText.stringField(response.body(), "transferId")).matches(),
                "transferId must be a UUID: " + response.body());
        assertEquals(950_000L, balance(A), "ACC-A balance after the transfer");
        assertEquals(1_050_000L, balance(B), "ACC-B balance after the transfer");
        assertReconciled("after one healthy transfer", 2 * OPENING);
    }

    @Test
    void ledgerShowsDebitThenCreditWithBalanceAfter() {
        // Proves: INV-PAIRED and INV-LEDGER in the data: one DEBIT and one CREDIT with the balances after the movement.
        Response response = transfer(newKey(), A, B, STANDARD);
        assertEquals(201, response.status(), response.body());
        List<String> debits = JsonText.arrayObjects(http.get("/accounts/" + A + "/ledger").body(), null);
        List<String> credits = JsonText.arrayObjects(http.get("/accounts/" + B + "/ledger").body(), null);
        assertEquals(1, debits.size(), "ACC-A has exactly one ledger entry");
        assertEquals(1, credits.size(), "ACC-B has exactly one ledger entry");
        String debit = debits.get(0);
        String credit = credits.get(0);
        assertEquals("DEBIT", JsonText.stringField(debit, "direction"), debit);
        assertEquals("CREDIT", JsonText.stringField(credit, "direction"), credit);
        assertEquals(A, JsonText.stringField(debit, "accountId"), debit);
        assertEquals(B, JsonText.stringField(credit, "accountId"), credit);
        assertEquals(STANDARD, JsonText.longField(debit, "amountMinor"), debit);
        assertEquals(STANDARD, JsonText.longField(credit, "amountMinor"), credit);
        assertEquals(950_000L, JsonText.longField(debit, "balanceAfterMinor"), "balance after the DEBIT");
        assertEquals(1_050_000L, JsonText.longField(credit, "balanceAfterMinor"), "balance after the CREDIT");
        assertEquals(JsonText.stringField(response.body(), "transferId"), JsonText.stringField(debit, "transferId"),
                "the DEBIT belongs to the transfer");
        assertEquals(JsonText.stringField(debit, "transferId"), JsonText.stringField(credit, "transferId"),
                "both entries belong to the same transfer");
        assertTrue(JsonText.longField(debit, "id") < JsonText.longField(credit, "id"), "the DEBIT is written before the CREDIT");
        assertTrue(debit.contains("\"createdAt\":\""), "ledger entries carry createdAt: " + debit);
    }

    @Test
    void sameBodyWithANewKeyIsANewTransfer() {
        // Proves: idempotency is by key, not by body: the same body with another key moves money again.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        Response second = transfer(newKey(), A, B, STANDARD);
        assertEquals(201, second.status(), second.body());
        assertEquals(900_000L, balance(A), "two distinct keys, two movements");
        assertEquals(1_100_000L, balance(B), "two distinct keys, two movements");
        assertReconciled("after two transfers with different keys", 2 * OPENING);
    }

    @Test
    void aTransferLeavesOtherAccountsUntouchedAndBumpsTheVersionOfTheTwoInvolved() {
        // Proves: only the two accounts of the transfer change; the version projection moves with the balance.
        assertEquals(200, resetFixture(3, OPENING).status());
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        assertEquals(OPENING, balance("ACC-C"), "ACC-C is not involved");
        assertEquals(0L, JsonText.longField(account("ACC-C").body(), "version"), "ACC-C version unchanged");
        assertTrue(JsonText.longField(account(A).body(), "version") > 0, "ACC-A version increased");
        assertTrue(JsonText.longField(account(B).body(), "version") > 0, "ACC-B version increased");
        assertReconciled("after a transfer among three accounts", 3 * OPENING);
    }

    // ------------------------------------------------------------------ idempotency

    @Test
    void replayWithTheSameKeyGives200ReplayedTrueAndBalancesUnchanged() {
        // Proves: INV-ONCE: one key moves money at most once; the replay returns the original transfer.
        String key = newKey();
        Response first = transfer(key, A, B, STANDARD);
        assertEquals(201, first.status(), first.body());
        Response replay = transfer(key, A, B, STANDARD);
        assertEquals(200, replay.status(), replay.body());
        assertTrue(replay.bodyContains("\"replayed\":true"), "the second call is a replay: " + replay.body());
        assertEquals(JsonText.stringField(first.body(), "transferId"), JsonText.stringField(replay.body(), "transferId"),
                "the replay returns the SAME transfer");
        assertEquals(950_000L, balance(A), "INV-ONCE: ACC-A moved once");
        assertEquals(1_050_000L, balance(B), "INV-ONCE: ACC-B moved once");
    }

    @Test
    void replayDoesNotAddLedgerEntries() {
        // Proves: INV-ONCE in the ledger: a replay writes nothing.
        String key = newKey();
        assertEquals(201, transfer(key, A, B, STANDARD).status());
        assertEquals(200, transfer(key, A, B, STANDARD).status());
        assertEquals(200, transfer(key, A, B, STANDARD).status());
        assertEquals(2L, ledgerEntryCount(), "one transfer is exactly two ledger entries, however often it is replayed");
        assertEquals(1, JsonText.arrayObjects(http.get("/accounts/" + A + "/ledger").body(), null).size());
        assertReconciled("after replays", 2 * OPENING);
    }

    @Test
    void keyReusedWithAnotherAmountGives422IdempotencyKeyReusedAndMovesNothingMore() {
        // Proves: the same key with a different amount is rejected, never replayed and never executed.
        String key = newKey();
        assertEquals(201, transfer(key, A, B, STANDARD).status());
        Response reused = transfer(key, A, B, 60_000L);
        assertErrorShape(reused, 422, "idempotency_key_reused");
        assertEquals(950_000L, balance(A), "the rejected reuse moved nothing");
        assertEquals(1_050_000L, balance(B), "the rejected reuse moved nothing");
        assertEquals(2L, ledgerEntryCount(), "the rejected reuse wrote nothing");
    }

    @Test
    void keyReusedWithAnotherAccountPairGives422IdempotencyKeyReused() {
        // Proves: the same key with the reversed pair or another target is rejected as a reuse.
        assertEquals(200, resetFixture(3, OPENING).status());
        String key = newKey();
        assertEquals(201, transfer(key, A, B, STANDARD).status());
        assertErrorShape(transfer(key, B, A, STANDARD), 422, "idempotency_key_reused");
        assertErrorShape(transfer(key, A, "ACC-C", STANDARD), 422, "idempotency_key_reused");
        assertEquals(OPENING, balance("ACC-C"), "the rejected reuse did not touch ACC-C");
        assertEquals(950_000L, balance(A), "only the first execution moved money");
        assertEquals(2L, ledgerEntryCount(), "only the first execution wrote ledger entries");
    }

    // ------------------------------------------------------------------ validation (400)

    @Test
    void missingIdempotencyKeyHeaderGives400() {
        // Proves: the Idempotency-Key header is mandatory.
        Response response = http.post("/transfers", transferBody(A, B, STANDARD, null), Map.of());
        assertErrorShape(response, 400, "invalid_request");
        assertNothingWritten("after a request without Idempotency-Key");
    }

    @Test
    void tooShortIdempotencyKeyGives400() {
        // Proves: keys shorter than 8 characters are refused (7 characters here).
        Response response = transfer("abcdefg", A, B, STANDARD);
        assertErrorShape(response, 400, "invalid_request");
        assertNothingWritten("after a too short key");
    }

    @Test
    void tooLongIdempotencyKeyGives400AndTheLongestAllowedKeyWorks() {
        // Proves: the 64 character limit is exact: 65 is refused, 64 is accepted.
        Response tooLong = transfer("k".repeat(65), A, B, STANDARD);
        assertErrorShape(tooLong, 400, "invalid_request");
        Response longest = transfer("k".repeat(64), A, B, STANDARD);
        assertEquals(201, longest.status(), "a 64 character key is valid: " + longest.body());
    }

    @Test
    void idempotencyKeyWithBadCharactersGives400() {
        // Proves: only [A-Za-z0-9_-] is allowed in a key.
        for (String key : List.of("bad key with spaces", "dots.are.not.allowed", "semi;colon;key1", "slash/key/12345")) {
            Response response = transfer(key, A, B, STANDARD);
            assertErrorShape(response, 400, "invalid_request");
        }
        assertNothingWritten("after keys with bad characters");
    }

    @Test
    void missingBodyOrEmptyObjectGives400() {
        // Proves: a request without a usable body is a 400, never a 500.
        Response noBody = http.post("/transfers", null, Map.of("Idempotency-Key", newKey()));
        assertErrorShape(noBody, 400, "invalid_request");
        Response empty = http.post("/transfers", "{}", Map.of("Idempotency-Key", newKey()));
        assertErrorShape(empty, 400, "invalid_request");
        assertNothingWritten("after requests without a usable body");
    }

    @Test
    void sameSourceAndTargetAccountGives400() {
        // Proves: from and to must differ (also a CHECK in the schema).
        Response response = transfer(newKey(), A, A, STANDARD);
        assertErrorShape(response, 400, "invalid_request");
        assertNothingWritten("after a transfer to the same account");
    }

    @Test
    void zeroAndNegativeAmountsGive400() {
        // Proves: amounts below 1 minor unit are refused.
        for (long amount : new long[] {0L, -1L, -50_000L}) {
            Response response = transfer(newKey(), A, B, amount);
            assertErrorShape(response, 400, "invalid_request");
        }
        assertNothingWritten("after zero and negative amounts");
    }

    @Test
    void amountAboveTheMaximumGives400() {
        // Proves: amounts above 100000000 minor units are refused by validation (not by the balance check).
        Response response = transfer(newKey(), A, B, 100_000_001L);
        assertErrorShape(response, 400, "invalid_request");
        assertNothingWritten("after an amount above the maximum");
    }

    @Test
    void theMaximumAmountPassesValidationAndIsRefusedOnlyForInsufficientFunds() {
        // Proves: 100000000 is inside the validated range: the 422 comes from the funds check, not from a 400.
        Response response = transfer(newKey(), A, B, 100_000_000L);
        assertErrorShape(response, 422, "insufficient_funds");
        assertNothingWritten("after the maximum amount against a 1,000,000 balance");
    }

    @Test
    void missingOrNonNumericAmountGives400() {
        // Proves: a body without a usable amountMinor is a 400.
        Response missing = http.post("/transfers", "{\"from\":\"ACC-A\",\"to\":\"ACC-B\"}", Map.of("Idempotency-Key", newKey()));
        assertErrorShape(missing, 400, "invalid_request");
        Response text = http.post("/transfers", "{\"from\":\"ACC-A\",\"to\":\"ACC-B\",\"amountMinor\":\"abc\"}",
                Map.of("Idempotency-Key", newKey()));
        assertErrorShape(text, 400, "invalid_request");
        assertNothingWritten("after bodies without a usable amount");
    }

    /** A transfer body ACC-A to ACC-B whose amountMinor is the given RAW JSON text (a number, a string, a boolean ...). */
    private static String rawAmountBody(String amountJson) {
        return "{\"from\":\"" + A + "\",\"to\":\"" + B + "\",\"amountMinor\":" + amountJson + "}";
    }

    @Test
    void nonIntegralOrNonNumericAmountIsRejectedWith400AndMovesNoMoney() {
        // Proves: money is an exact whole number of minor units: a fraction, a JSON string, the exponent form and a boolean are
        // all 400 invalid_request (never silently truncated, converted or coerced) and nothing is written.
        for (String amountJson : List.of("500.5", "\"50000\"", "5e4", "true")) {
            Response response = http.post("/transfers", rawAmountBody(amountJson), Map.of("Idempotency-Key", newKey()));
            assertErrorShape(response, 400, "invalid_request");
            assertNothingWritten("after the amountMinor value " + amountJson);
        }
    }

    @Test
    void accountIdsWithBadCharactersOrLengthGive400() {
        // Proves: ids match [A-Za-z0-9-]{1,32} in both body fields.
        for (String bad : List.of("ACC_A", "ACC A", "ACC.A", "A".repeat(33), "")) {
            Response badFrom = transfer(newKey(), bad, B, STANDARD);
            assertErrorShape(badFrom, 400, "invalid_request");
            Response badTo = transfer(newKey(), A, bad, STANDARD);
            assertErrorShape(badTo, 400, "invalid_request");
        }
        assertNothingWritten("after bad account ids");
    }

    // ------------------------------------------------------------------ unknown accounts and funds

    @Test
    void unknownSourceAccountGives404AndWritesNothing() {
        // Proves: a well-formed id that does not exist is a 404, never a 500.
        Response response = transfer(newKey(), "ACC-ZZZ", B, STANDARD);
        assertErrorShape(response, 404, "unknown_account");
        assertNothingWritten("after an unknown source account");
    }

    @Test
    void unknownTargetAccountGives404AndTheDebitIsNotApplied() {
        // Proves: with an unknown target the already validated source is NOT debited (checks come before writes).
        Response response = transfer(newKey(), A, "ACC-ZZZ", STANDARD);
        assertErrorShape(response, 404, "unknown_account");
        assertNothingWritten("after an unknown target account");
    }

    @Test
    void insufficientFundsGives422AndNothingIsWritten() {
        // Proves: INV-NONNEG and atomicity: a transfer above the balance writes neither balance nor ledger.
        Response response = transfer(newKey(), A, B, OPENING + 1);
        assertErrorShape(response, 422, "insufficient_funds");
        assertNothingWritten("after an insufficient funds refusal");
    }

    @Test
    void spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused() {
        // Proves: the boundary of the funds check is exact (balance >= amount).
        Response all = transfer(newKey(), A, B, OPENING);
        assertEquals(201, all.status(), all.body());
        assertEquals(0L, JsonText.longField(all.body(), "fromBalanceMinor"), "the source is exactly empty");
        assertEquals(2 * OPENING, JsonText.longField(all.body(), "toBalanceMinor"), "the target received everything");
        Response oneMore = transfer(newKey(), A, B, 1L);
        assertErrorShape(oneMore, 422, "insufficient_funds");
        assertEquals(0L, balance(A), "INV-NONNEG: the empty account stays at zero");
        assertEquals(2L, ledgerEntryCount(), "only the first transfer is in the ledger");
        assertReconciled("after emptying an account", 2 * OPENING);
    }

    // ------------------------------------------------------------------ concurrency

    @Test
    void concurrentMixedTransfersKeepTheTotalAndReconcile() {
        // Proves: INV-TOTAL and INV-LEDGER under 60 simultaneous opposite-direction transfers on the same two rows.
        List<Response> responses = mixedTransfersTogether(60, STANDARD, null);
        awaitPoolIdle();
        int committed = assertOnlyCommittedOrAllowedRefusals(responses);
        assertTrue(committed >= 1, "at least one transfer must commit");
        assertEquals(2L * committed, ledgerEntryCount(), "INV-PAIRED: two ledger entries per committed transfer");
        assertReconciled("after 60 concurrent mixed transfers", 2 * OPENING);
        assertEquals(2 * OPENING, balance(A) + balance(B), "INV-TOTAL: 2000000 minor units across both accounts");
        if (committed == 60) {
            assertEquals(OPENING, balance(A), "30 transfers each way cancel out");
            assertEquals(OPENING, balance(B), "30 transfers each way cancel out");
        }
    }

    @Test
    void concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays() {
        // Proves: INV-ONCE under a race: ten threads, one key, one body: exactly one 201, the rest replays, money moved once.
        String key = newKey();
        List<Callable<Response>> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            tasks.add(() -> transfer(key, A, B, STANDARD));
        }
        List<Response> responses = Concurrent.valuesTogether(tasks);
        awaitPoolIdle();
        int created = countStatus(responses, 201);
        int replays = countStatus(responses, 200);
        for (Response response : responses) {
            if (response.status() == 200) {
                assertTrue(response.bodyContains("\"replayed\":true"), "a 200 must be a replay: " + response.body());
            } else if (response.status() != 201) {
                assertTrue(tolerateTransientRefusals() && response.status() == 503,
                        "unexpected status in the duplicate-key race: " + response.status() + " " + response.body());
            }
        }
        if (tolerateTransientRefusals()) {
            assertTrue(created <= 1, "INV-ONCE: at most one execution, got " + created);
        } else {
            assertEquals(1, created, "INV-ONCE: exactly one request commits");
            assertEquals(9, replays, "INV-ONCE: all the others are replays");
        }
        assertEquals(OPENING - created * STANDARD, balance(A), "INV-ONCE: ACC-A moved once at most");
        assertEquals(OPENING + created * STANDARD, balance(B), "INV-ONCE: ACC-B moved once at most");
        assertEquals(2L * created, ledgerEntryCount(), "INV-ONCE: one pair of ledger entries at most");
        assertReconciled("after the duplicate-key race", 2 * OPENING);
    }

    @Test
    void concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422() {
        // Proves: INV-ONCE wins over the funds check: ACC-A holds EXACTLY the amount, eight threads race with the same key;
        // the losers must replay the winner (200) and never answer 422 insufficient_funds because the winner already spent it.
        assertEquals(200, resetFixture(2, STANDARD).status(), "the fixture with exactly one transfer of funds");
        String key = newKey();
        List<Callable<Response>> tasks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            tasks.add(() -> transfer(key, A, B, STANDARD));
        }
        List<Response> responses = Concurrent.valuesTogether(tasks);
        awaitPoolIdle();
        int created = countStatus(responses, 201);
        for (Response response : responses) {
            if (response.status() == 200) {
                assertTrue(response.bodyContains("\"replayed\":true"), "a 200 must be a replay: " + response.body());
            } else if (response.status() != 201) {
                assertNotEquals(422, response.status(), "a duplicate of a committed key must replay, not fail the funds check: "
                        + response.body());
                assertTrue(tolerateTransientRefusals() && response.status() == 503,
                        "unexpected status in the exact-funds duplicate-key race: " + response.status() + " " + response.body());
            }
        }
        assertTrue(created <= 1, "INV-ONCE: at most one execution, got " + created);
        if (!tolerateTransientRefusals()) {
            assertEquals(1, created, "INV-ONCE: exactly one request commits");
            assertEquals(7, countStatus(responses, 200), "INV-ONCE: all the others are replays");
        }
        // When nothing committed (only possible where transient refusals are tolerated) the fixture is simply unchanged.
        assertEquals(STANDARD - created * STANDARD, balance(A), "ACC-A is empty after the one execution");
        assertEquals(STANDARD + created * STANDARD, balance(B), "ACC-B holds both balances after the one execution");
        assertEquals(2L * created, ledgerEntryCount(), "one pair of ledger entries at most");
        assertReconciled("after the exact-funds duplicate-key race", 2 * STANDARD);
        // The base class resets the default fixture (two accounts of 1,000,000) before every test, so nothing leaks onward.
    }

    private int assertOnlyCommittedOrAllowedRefusals(List<Response> responses) {
        int committed = 0;
        for (Response response : responses) {
            if (response.status() == 201) {
                committed++;
            } else {
                // 503 db_busy is a legitimate answer when no pooled connection frees up within the 1 s connection timeout
                // (60 simultaneous requests against a pool of 10); it never moves money, the invariants below still apply.
                assertTrue((tolerateTransientRefusals() && response.status() == 503) || isDbBusy(response),
                        "only 201 is acceptable here (503 db_busy when the pool is exhausted, or 503 where the adapter documents"
                                + " transient refusals): " + response.status() + " " + response.body());
            }
        }
        return committed;
    }

    /** True for 503 with the error code {@code db_busy} (no database connection became free in time). */
    private static boolean isDbBusy(Response response) {
        return response.status() == 503 && response.bodyContains("\"error\":\"db_busy\"");
    }

    // ------------------------------------------------------------------ injected failures

    private void assertInjectedFailureRollsBack(String failAt) {
        String key = newKey();
        Response failed = labTransfer(key, A, B, STANDARD, labOptions(null, null, null, null, failAt));
        assertErrorShape(failed, 500, "injected_failure");
        assertNothingWritten("after an injected failure " + failAt + " (all legs must roll back)");
        // The key was rolled back with the rest, so it is still free: the retry executes for the first time.
        Response retry = transfer(key, A, B, STANDARD);
        assertEquals(201, retry.status(), "the key of a rolled-back transfer can be used again: " + retry.body());
        assertTrue(retry.bodyContains("\"replayed\":false"), "no replay: nothing had been committed: " + retry.body());
        assertEquals(OPENING - STANDARD, balance(A), "the retry moved money exactly once");
    }

    @Test
    void injectedFailureAfterDebitRollsBackBothLegs() {
        // Proves: atomicity: a failure after the debit leaves balances and ledger unchanged.
        assertInjectedFailureRollsBack("AFTER_DEBIT");
    }

    @Test
    void injectedFailureAfterCreditRollsBackBothLegs() {
        // Proves: atomicity: a failure after the credit leaves balances and ledger unchanged.
        assertInjectedFailureRollsBack("AFTER_CREDIT");
    }

    @Test
    void injectedFailureAfterLedgerRollsBackEverything() {
        // Proves: atomicity: a failure after the ledger inserts rolls back balances, transfer row and ledger entries.
        assertInjectedFailureRollsBack("AFTER_LEDGER");
    }

    // ------------------------------------------------------------------ strategies

    @Test
    void labPersistenceAdvertisesTheNameAndTheSupportedStrategies() {
        // Proves: GET /lab/persistence reports exactly the strategies the adapter supports.
        Response response = http.get("/lab/persistence");
        assertEquals(200, response.status(), response.body());
        assertEquals(persistenceName(), JsonText.stringField(response.body(), "persistence"), response.body());
        for (Strategy strategy : Strategy.values()) {
            assertEquals(supportedStrategies().contains(strategy), response.bodyContains("\"" + strategy.name() + "\""),
                    strategy + " advertised exactly when supported by " + persistenceName() + ": " + response.body());
        }
    }

    @Test
    void adminStatsReportTheActivePersistence() {
        // Proves: GET /admin/stats names the adapter that is running (the adapter is chosen at start).
        assertEquals(persistenceName(), JsonText.stringField(stats().body(), "persistence"), stats().body());
    }

    @Test
    void everySupportedStrategyCompletesAHealthyTransferAndKeepsTheTotal() {
        // Proves: each supported strategy is wired and moves money correctly when uncontended.
        int done = 0;
        for (Strategy strategy : supportedStrategies()) {
            Response response = labTransfer(newKey(), A, B, STANDARD, labOptions(strategy.name(), null, null, null, null));
            assertEquals(201, response.status(), strategy + " -> " + response.body());
            assertEquals(strategy.name(), JsonText.stringField(response.body(), "strategy"), response.body());
            done++;
        }
        assertTrue(done >= 2, "every adapter supports at least two strategies");
        assertEquals(OPENING - done * STANDARD, balance(A), "each strategy moved money once");
        assertReconciled("after one transfer per supported strategy", 2 * OPENING);
    }

    @Test
    void unsupportedStrategiesAreRefusedWith400UnsupportedOptionAndWriteNothing() {
        // Proves: a strategy the adapter cannot run is a client error, never a silent fallback (empty set for jdbc).
        assertEquals(Strategy.values().length, supportedStrategies().size() + unsupportedStrategies().size(),
                "supported and unsupported sets partition the strategies");
        for (Strategy strategy : unsupportedStrategies()) {
            Response response = labTransfer(newKey(), A, B, STANDARD, labOptions(strategy.name(), null, null, null, null));
            assertErrorShape(response, 400, "unsupported_option");
        }
        assertNothingWritten("after refused strategies");
    }

    private void assertStrategyPreservesTotal(Strategy strategy, int threads) {
        if (!supportedStrategies().contains(strategy)) {
            Response refused = labTransfer(newKey(), A, B, STANDARD, labOptions(strategy.name(), null, null, null, null));
            assertErrorShape(refused, 400, "unsupported_option");
            return;
        }
        boolean refusalsAllowed = strategy == Strategy.OPTIMISTIC || tolerateTransientRefusals();
        List<Response> responses = mixedTransfersTogether(threads, STANDARD, labOptions(strategy.name(), null, null, null, null));
        awaitPoolIdle();
        int committed = 0;
        for (Response response : responses) {
            if (response.status() == 201) {
                committed++;
            } else {
                // 503 db_busy (pool exhausted for more than the 1 s connection timeout) is legitimate for every strategy.
                assertTrue(isDbBusy(response) || (refusalsAllowed && response.status() == 503
                                && (response.bodyContains("try_again") || response.bodyContains("db_busy"))),
                        strategy + ": only 201 (or a documented 503: db_busy, or try_again for retry exhaustion) is acceptable: "
                                + response.status() + " " + response.body());
            }
        }
        assertTrue(committed >= 1, strategy + ": at least one transfer must commit");
        assertEquals(2L * committed, ledgerEntryCount(), strategy + " INV-PAIRED: two entries per committed transfer");
        assertReconciled("after concurrent " + strategy + " transfers", 2 * OPENING);
    }

    @Test
    void pessimisticStrategyPreservesTheTotalUnderConcurrency() {
        // Proves: row locks (FOR UPDATE in id order) keep INV-TOTAL and INV-LEDGER under 40 simultaneous transfers.
        assertStrategyPreservesTotal(Strategy.PESSIMISTIC, 40);
    }

    @Test
    void optimisticStrategyPreservesTheTotalUnderConcurrency() {
        // Proves: version checks plus bounded retry keep INV-TOTAL under contention (503 try_again is allowed, lost money is not).
        assertStrategyPreservesTotal(Strategy.OPTIMISTIC, 20);
    }

    @Test
    void conditionalUpdateStrategyPreservesTheTotalUnderConcurrency() {
        // Proves: the single conditional UPDATE keeps INV-TOTAL and INV-LEDGER under 60 simultaneous transfers.
        assertStrategyPreservesTotal(Strategy.CONDITIONAL_UPDATE, 60);
    }

    @Test
    void labTransferEchoesStrategyAndIsolationAndUsesTheDefaultsWhenOmitted() {
        // Proves: the lab response reports the effective strategy/isolation/lockOrder (defaults when not requested).
        Response defaults = labTransfer(newKey(), A, B, STANDARD, null);
        assertEquals(201, defaults.status(), defaults.body());
        assertEquals("CONDITIONAL_UPDATE", JsonText.stringField(defaults.body(), "strategy"), defaults.body());
        assertEquals(isolationEcho("READ_COMMITTED"), JsonText.stringField(defaults.body(), "isolation"), defaults.body());
        assertTrue(defaults.bodyContains("\"lockOrder\":\""), "lockOrder is reported: " + defaults.body());
        Response serializable = labTransfer(newKey(), A, B, STANDARD,
                labOptions("CONDITIONAL_UPDATE", "SERIALIZABLE", "ID", null, null));
        assertEquals(201, serializable.status(), serializable.body());
        assertEquals(isolationEcho("SERIALIZABLE"), JsonText.stringField(serializable.body(), "isolation"), serializable.body());
        assertReconciled("after lab transfers with echoed options", 2 * OPENING);
    }

    // ------------------------------------------------------------------ reading

    @Test
    void listingAccountsReturnsTheFixtureOrderedById() {
        // Proves: GET /accounts shape and ordering.
        Response response = http.get("/accounts");
        assertEquals(200, response.status(), response.body());
        List<String> accounts = JsonText.arrayObjects(response.body(), null);
        assertEquals(2, accounts.size(), "the default fixture has two accounts: " + response.body());
        assertEquals(A, JsonText.stringField(accounts.get(0), "id"), "ordered by id");
        assertEquals(B, JsonText.stringField(accounts.get(1), "id"), "ordered by id");
        assertEquals("Asha Rao", JsonText.stringField(accounts.get(0), "holder"));
        assertEquals("Bala Iyer", JsonText.stringField(accounts.get(1), "holder"));
        for (String account : accounts) {
            assertEquals("INR", JsonText.stringField(account, "currency"), account);
            assertEquals(OPENING, JsonText.longField(account, "balanceMinor"), account);
            assertTrue(account.contains("\"version\":"), "version is reported: " + account);
        }
    }

    @Test
    void readingAnUnknownOrMalformedAccountIdFailsCleanly() {
        // Proves: unknown id is 404 unknown_account (also for the ledger), a malformed id is 400, never 500.
        assertErrorShape(http.get("/accounts/ACC-ZZZ"), 404, "unknown_account");
        assertErrorShape(http.get("/accounts/ACC-ZZZ/ledger"), 404, "unknown_account");
        assertErrorShape(http.get("/accounts/ACC_A"), 400, "invalid_request");
        assertErrorShape(http.get("/accounts/" + "A".repeat(33)), 400, "invalid_request");
    }

    @Test
    void ledgerLimitBoundsAreEnforced() {
        // Proves: limit must be 1..200: 0, 201, negative and non-numeric values are 400; 1, 200 and the default are 200.
        for (String limit : List.of("0", "201", "-1", "abc")) {
            Response response = http.get("/accounts/" + A + "/ledger?limit=" + limit);
            assertErrorShape(response, 400, "invalid_request");
        }
        for (String path : List.of("?limit=1", "?limit=200", "")) {
            Response response = http.get("/accounts/" + A + "/ledger" + path);
            assertEquals(200, response.status(), path + " -> " + response.body());
        }
    }

    @Test
    void ledgerIsNewestFirstAndRespectsTheLimit() {
        // Proves: ordering (newest first) and the limit parameter of the ledger endpoint.
        for (int i = 0; i < 3; i++) {
            assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        }
        List<String> all = JsonText.arrayObjects(http.get("/accounts/" + A + "/ledger").body(), null);
        assertEquals(3, all.size(), "three debits on ACC-A");
        List<String> limited = JsonText.arrayObjects(http.get("/accounts/" + A + "/ledger?limit=2").body(), null);
        assertEquals(2, limited.size(), "limit=2 returns two entries");
        assertEquals(850_000L, JsonText.longField(limited.get(0), "balanceAfterMinor"), "newest entry first");
        assertEquals(900_000L, JsonText.longField(limited.get(1), "balanceAfterMinor"), "then the previous one");
        assertTrue(JsonText.longField(limited.get(0), "id") > JsonText.longField(limited.get(1), "id"), "ids descend");
        assertNotEquals(all.get(0), all.get(2), "entries are distinct");
    }

    @Test
    void reconciliationHasEveryDocumentedFieldAndIsOkOnAHealthyFixture() {
        // Proves: the shape of GET /audit/reconciliation and its values on the untouched fixture.
        Response response = reconciliation();
        String body = response.body();
        for (String field : List.of("ok", "totalBalanceMinor", "totalOpeningMinor", "totalOk", "ledgerEntries",
                "unpairedTransfers", "accounts")) {
            assertTrue(body.contains("\"" + field + "\":"), "field " + field + " in " + body);
        }
        String top = JsonText.withoutArray(body, "accounts");
        assertTrue(JsonText.boolField(top, "ok"), body);
        assertTrue(JsonText.boolField(top, "totalOk"), body);
        assertEquals(2 * OPENING, JsonText.longField(top, "totalBalanceMinor"), body);
        assertEquals(2 * OPENING, JsonText.longField(top, "totalOpeningMinor"), body);
        assertEquals(0L, JsonText.longField(top, "ledgerEntries"), body);
        assertEquals(0L, JsonText.longField(top, "unpairedTransfers"), body);
        List<String> accounts = JsonText.arrayObjects(body, "accounts");
        assertEquals(2, accounts.size(), body);
        for (String account : accounts) {
            for (String field : List.of("id", "balanceMinor", "openingMinor", "creditsMinor", "debitsMinor", "expectedMinor", "ok")) {
                assertTrue(account.contains("\"" + field + "\":"), "account field " + field + " in " + account);
            }
            assertEquals(JsonText.longField(account, "balanceMinor"), JsonText.longField(account, "expectedMinor"), account);
        }
        assertFalse(body.contains("\"ok\":false"), "no failing invariant on a healthy fixture: " + body);
    }
}
