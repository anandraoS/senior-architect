package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * The token-protected administration endpoints (the token is random per test run, see {@code AbstractPocketBankTest}). The
 * case "no token configured" lives in {@code AdminDisabledApiTest} because it needs its own context. Shares the schema
 * {@code pocketbank_test} with the other classes and must not run in parallel.
 */
@Timeout(120)
class AdminApiTest extends AbstractPocketBankTest {

    private static final String WRONG_TOKEN = "wrong-token-not-real";
    private static final String CONFIRM = "confirm=RESET-POCKETBANK";

    private static Map<String, String> auth(String token) {
        return Map.of("X-Admin-Token", token);
    }

    private Response reset(String query, String token) {
        return http.post("/admin/fixture/reset" + query, null, token == null ? Map.of() : auth(token));
    }

    @Test
    void aWrongOrMissingTokenGives401OnEveryAdminEndpointAndChangesNothing() {
        // Proves: authentication comes first: 401 for GET stats, POST stats/reset and POST fixture/reset, state untouched.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        for (Map<String, String> headers : List.of(auth(WRONG_TOKEN), Map.<String, String>of())) {
            Response stats = http.get("/admin/stats", headers);
            assertEquals(401, stats.status(), stats.body());
            assertTrue(stats.bodyContains("\"error\":\"unauthorized\""), stats.body());
            assertEquals(401, http.post("/admin/stats/reset", null, headers).status());
            assertEquals(401, http.post("/admin/fixture/reset?balanceMinor=5&accounts=2&" + CONFIRM, null, headers).status());
        }
        assertEquals(OPENING - STANDARD, balance(A), "the refused reset did not touch the fixture");
        assertEquals(1, counter("committed"), "the refused stats reset did not zero the counters");
    }

    @Test
    void theWrongTokenIsNeverEchoedInTheErrorBody() {
        // Proves: a presented secret is not reflected back to the caller.
        Response response = http.get("/admin/stats", auth(WRONG_TOKEN));
        assertEquals(401, response.status(), response.body());
        assertFalse(response.bodyContains(WRONG_TOKEN), "the presented token must not appear in the body: " + response.body());
        assertFalse(response.bodyContains(TOKEN), "the real token must not appear in the body");
    }

    @Test
    void resetWithoutTheExactConfirmValueGives400AndChangesNothing() {
        // Proves: INV-ONCE of the destructive endpoint: only confirm=RESET-POCKETBANK (exact) empties the ledger.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        for (String query : List.of("?balanceMinor=1000000&accounts=2", "?confirm=yes", "?confirm=reset-pocketbank",
                "?confirm=RESET-POCKETBANK%20", "?confirm=RESET-PHONERUSH", "")) {
            Response response = reset(query, TOKEN);
            assertEquals(400, response.status(), query + " -> " + response.body());
            assertTrue(response.bodyContains("\"error\":\"invalid_request\""), response.body());
        }
        assertEquals(OPENING - STANDARD, balance(A), "the ledger and balances are intact");
        assertEquals(2L, ledgerEntryCount(), "the ledger is intact");
    }

    @Test
    void resetRangesAreEnforcedForAccountsAndBalance() {
        // Proves: accounts must be 2..20 and balanceMinor 0..100000000; anything else is 400 and changes nothing.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        for (String query : List.of("?accounts=1&", "?accounts=21&", "?accounts=0&", "?accounts=-3&", "?accounts=abc&",
                "?balanceMinor=-1&", "?balanceMinor=100000001&", "?balanceMinor=abc&")) {
            Response response = reset(query + CONFIRM, TOKEN);
            assertEquals(400, response.status(), query + " -> " + response.body());
            assertTrue(response.bodyContains("\"error\":\"invalid_request\""), response.body());
        }
        assertEquals(OPENING - STANDARD, balance(A), "no refused reset changed anything");
    }

    @Test
    void resetBoundaryValuesAreAccepted() {
        // Proves: the range ends are inclusive: 2 accounts with balance 0 and 20 accounts with 100000000.
        Response zero = reset("?balanceMinor=0&accounts=2&" + CONFIRM, TOKEN);
        assertEquals(200, zero.status(), zero.body());
        assertEquals(0L, JsonText.longField(zero.body(), "totalMinor"), zero.body());
        assertEquals(0L, balance(A), "balance 0 is a valid opening balance");
        Response big = reset("?balanceMinor=100000000&accounts=20&" + CONFIRM, TOKEN);
        assertEquals(200, big.status(), big.body());
        assertEquals(20, JsonText.intField(big.body(), "accounts"), big.body());
        assertEquals(2_000_000_000L, JsonText.longField(big.body(), "totalMinor"), big.body());
        assertEquals(20, JsonText.arrayObjects(http.get("/accounts").body(), null).size(), "twenty accounts exist");
        assertReconciled("after the boundary reset", 2_000_000_000L);
    }

    @Test
    void resetWithFiveAccountsCreatesAccCThroughAccE() {
        // Proves: accounts=5 upserts ACC-A..ACC-E with the same opening balance and the documented response shape.
        Response response = reset("?balanceMinor=1000000&accounts=5&" + CONFIRM, TOKEN);
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"accounts\":5"), response.body());
        assertTrue(response.bodyContains("\"balanceMinor\":1000000"), response.body());
        assertTrue(response.bodyContains("\"totalMinor\":5000000"), response.body());
        for (String id : List.of("ACC-A", "ACC-B", "ACC-C", "ACC-D", "ACC-E")) {
            assertEquals(1_000_000L, balance(id), id + " exists with the opening balance");
        }
        assertEquals(404, http.get("/accounts/ACC-F").status(), "no sixth account");
        assertReconciled("after a five-account reset", 5_000_000L);
    }

    @Test
    void resetWithFewerAccountsDeletesTheExtraOnes() {
        // Proves: a smaller account count removes the accounts beyond it (ledger is emptied first, so the delete is safe).
        assertEquals(200, reset("?balanceMinor=1000000&accounts=5&" + CONFIRM, TOKEN).status());
        assertEquals(200, reset("?balanceMinor=1000000&accounts=2&" + CONFIRM, TOKEN).status());
        assertEquals(404, http.get("/accounts/ACC-E").status(), "ACC-E was deleted");
        assertEquals(2, JsonText.arrayObjects(http.get("/accounts").body(), null).size(), "two accounts remain");
    }

    @Test
    void resetEmptiesLedgerAndTransfersAndFreesTheIdempotencyKeys() {
        // Proves: the reset truncates ledger and transfers of THIS schema: the old key can execute again afterwards.
        String key = newKey();
        assertEquals(201, transfer(key, A, B, STANDARD).status());
        Response response = reset("?balanceMinor=1000000&accounts=2&" + CONFIRM, TOKEN);
        assertEquals(200, response.status(), response.body());
        assertTrue(response.body().contains("\"totalMinor\":2000000"), response.body());
        assertEquals(0L, ledgerEntryCount(), "the ledger is empty after the reset");
        assertEquals(OPENING, balance(A), "balances are back at the opening balance");
        Response again = transfer(key, A, B, STANDARD);
        assertEquals(201, again.status(), "the key is new again after the reset: " + again.body());
        assertTrue(again.bodyContains("\"replayed\":false"), again.body());
    }

    @Test
    void statsHaveThePoolAndTransfersSectionsWithEveryDocumentedKey() {
        // Proves: the shape of GET /admin/stats (brief section 4).
        String body = stats().body();
        assertTrue(body.contains("\"persistence\":\""), body);
        assertTrue(body.contains("\"pool\":{"), body);
        assertTrue(body.contains("\"transfers\":{"), body);
        for (String key : List.of("active", "idle", "pending", "total", "max")) {
            assertTrue(body.contains("\"" + key + "\":"), "pool key " + key + " in " + body);
        }
        for (String key : List.of("attempts", "committed", "replayed", "retries", "insufficientFunds",
                "serializationFailures", "deadlocks", "versionConflicts", "lockTimeouts", "mongoTransient", "exhausted",
                "injectedFailures")) {
            assertTrue(body.contains("\"" + key + "\":"), "transfers counter " + key + " in " + body);
        }
        assertEquals(10, JsonText.intFieldInSection(body, "pool", "max"), "the default pool size is 10: " + body);
    }

    @Test
    void statsCountCommittedAndReplayedTransfers() {
        // Proves: counters move with traffic: one commit, one replay, one insufficient funds refusal.
        String key = newKey();
        assertEquals(201, transfer(key, A, B, STANDARD).status());
        assertEquals(200, transfer(key, A, B, STANDARD).status());
        assertEquals(422, transfer(newKey(), A, B, OPENING * 2).status());
        assertEquals(1, counter("committed"), "committed");
        assertEquals(1, counter("replayed"), "replayed");
        assertEquals(1, counter("insufficientFunds"), "insufficientFunds");
        assertTrue(counter("attempts") >= 2, "attempts counts every engine attempt");
    }

    @Test
    void statsResetZeroesEveryTransferCounter() {
        // Proves: POST /admin/stats/reset answers {"reset":true} and zeroes all counters.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        assertEquals(422, transfer(newKey(), A, B, OPENING * 2).status());
        assertTrue(counter("committed") >= 1, "precondition: traffic was counted");
        Response response = http.post("/admin/stats/reset", null, adminHeaders());
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"reset\":true"), response.body());
        String body = stats().body();
        for (String key : List.of("attempts", "committed", "replayed", "retries", "insufficientFunds",
                "serializationFailures", "deadlocks", "versionConflicts", "lockTimeouts", "mongoTransient", "exhausted",
                "injectedFailures")) {
            assertEquals(0, JsonText.intFieldInSection(body, "transfers", key), "counter " + key + " after the reset: " + body);
        }
    }

    @Test
    void statsReportTheActivePersistenceAsJdbc() {
        // Proves: the shared default context runs the JDBC adapter.
        assertEquals("jdbc", JsonText.stringField(stats().body(), "persistence"));
    }
}
