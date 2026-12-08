# Source listing B - tests

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-03` (run from the repository root).

Every test source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `src/test/java/com/senior/pocketbank/AdminApiTest.java` | 194 | `141543c038a9f115959bb9ba50c5fa8faec4c15d6b034ea25a14787f63accc19` |
| 2 | `src/test/java/com/senior/pocketbank/AdminDisabledApiTest.java` | 83 | `0bf0232aa84139821361a6991b90e67cfcf12552f5e45a66dd8bf2b8f17d8c7d` |
| 3 | `src/test/java/com/senior/pocketbank/ApiErrorShapeTest.java` | 129 | `0f9444963ac3903597991a520553e0f9c06aedad0115de94332c1e993f90d4ce` |
| 4 | `src/test/java/com/senior/pocketbank/DeadlockAndRetryTest.java` | 180 | `6738382e5a6ce5934566bfb7255cef4bb89c59346748f6eb6d934b6b091fe8d5` |
| 5 | `src/test/java/com/senior/pocketbank/JdbcTransferContractTest.java` | 24 | `ca5acb7547e16e0aec3aa4b88d510b81c2901c9da24a8e569bd012aacb41f1bd` |
| 6 | `src/test/java/com/senior/pocketbank/JpaTransferContractTest.java` | 37 | `13692a8921ba731de7d08db2c1b6c20a75e060d72e7bd71bc355fdcbff26b497` |
| 7 | `src/test/java/com/senior/pocketbank/LabEndpointsTest.java` | 185 | `949cf8f079c6384a634493dc7a8f3da53e7775e0ffd4a2a0b7a5f2e023f35371` |
| 8 | `src/test/java/com/senior/pocketbank/MongoTransferContractTest.java` | 88 | `417132e2d5245bf87c6b974d2e8f050189cd1fc93908600c62813cba2345aac5` |
| 9 | `src/test/java/com/senior/pocketbank/ReconciliationTest.java` | 161 | `9d5093d48b5adce507ecb8ebe2481a7bce40df4315a6aec8466c4af38a50021d` |
| 10 | `src/test/java/com/senior/pocketbank/RetryExhaustionTest.java` | 127 | `03c00f17048253ddff28d2c039210731406ade95b277afc5625023dfe71d77cb` |
| 11 | `src/test/java/com/senior/pocketbank/SchemaConstraintsTest.java` | 268 | `c4066405318af93110f6b3435d334380be95f92de8b9c02393879a40b210d845` |
| 12 | `src/test/java/com/senior/pocketbank/SecureDefaultsTest.java` | 218 | `7de647c437392f6c09b4511f6705ebb6faae64fc805a1250001a42b465c362c3` |
| 13 | `src/test/java/com/senior/pocketbank/TransferContractTest.java` | 678 | `b7e66196b5b598c9cf4baba5fd5209ce35276aa2fbc538c182a2fbfe98d83285` |
| 14 | `src/test/java/com/senior/pocketbank/UnsafeAndIsolationTest.java` | 201 | `c358015f4b67161e675aaa07ec05a85d081d7af0eaa76ce40f2b36e8f66969da` |
| 15 | `src/test/java/com/senior/pocketbank/engine/jdbc/SqlStatesTest.java` | 142 | `0b0b599c4ab8abde61c05c9f6268ceee31ef0dafbdb4f61fe23869a4eae32f91` |
| 16 | `src/test/java/com/senior/pocketbank/service/RetryPolicyTest.java` | 109 | `d4ea1491260fdd6494b9693f8ae84d66bfe4ace89535bd74f3703f2ce93fb90b` |
| 17 | `src/test/java/com/senior/pocketbank/support/AbstractPocketBankTest.java` | 269 | `ad1bf483ac4beefc1afa657430c346fa12c0f0beff7cd19fac45deb6ea13e36b` |
| 18 | `src/test/java/com/senior/pocketbank/support/Concurrent.java` | 86 | `75a660dcbfac37c40742fe5733a938f5f3290403e19224b315098ef66a7fd07e` |
| 19 | `src/test/java/com/senior/pocketbank/support/DbTestSupport.java` | 106 | `f9420ddfee35122bf79761678a92132030a502ef701dc31c92a57c54458287b3` |
| 20 | `src/test/java/com/senior/pocketbank/support/HttpSupport.java` | 94 | `b0f76a00f6ce6cc73885f5b9ef172df03a14aa2ec8d4225d138c2e156cbf459e` |
| 21 | `src/test/java/com/senior/pocketbank/support/JsonText.java` | 109 | `b369b655ce5e1c705a24fb200d05b36c8142afa7a03289e2f4378b9f345fd751` |
| 22 | `src/test/java/com/senior/pocketbank/support/Waits.java` | 44 | `b378d22c3a454a1ab0e7e4909277f40a73a2c7a88edcea7c008fbf6e58d51daa` |

## `src/test/java/com/senior/pocketbank/AdminApiTest.java`

`````java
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
`````

## `src/test/java/com/senior/pocketbank/AdminDisabledApiTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.HttpSupport.Response;

/**
 * Secure default: with NO admin token configured (empty value) every admin endpoint answers 503 {@code admin_disabled},
 * even to a caller that presents a token. Needs its own application context (the token property is the literal empty value
 * here, not the per-run placeholder); the context is closed after the class. The fixture is reset through the
 * {@code FixtureEngine} bean because the HTTP reset is exactly what is disabled. Shares the schema {@code pocketbank_test};
 * no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "pocketbank.admin.token=",
            AbstractPocketBankTest.LAB_ENABLED,
            "pocketbank.persistence=jdbc"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class AdminDisabledApiTest extends AbstractPocketBankTest {

    private static final String PRESENTED = "presented-token-not-real";

    @Override
    protected boolean adminTokenConfigured() {
        return false;
    }

    @Test
    void statsGives503AdminDisabledWithoutAToken() {
        // Proves: an empty configured token disables the admin API instead of accepting any caller.
        Response response = http.get("/admin/stats");
        assertEquals(503, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
    }

    @Test
    void everyAdminEndpointStaysClosedEvenWhenATokenIsPresented() {
        // Proves: presenting a token does not help, the token is not echoed, and the refused reset touched nothing.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        Map<String, String> headers = Map.of("X-Admin-Token", PRESENTED);
        List<Response> responses = List.of(
                http.get("/admin/stats", headers),
                http.post("/admin/stats/reset", null, headers),
                http.post("/admin/fixture/reset?balanceMinor=1000000&accounts=2&confirm=RESET-POCKETBANK", null, headers));
        for (Response response : responses) {
            assertEquals(503, response.status(), response.body());
            assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
            assertFalse(response.bodyContains(PRESENTED), response.body());
        }
        assertEquals(OPENING - STANDARD, balance(A), "the refused reset did not touch the fixture");
    }

    @Test
    void adminDisabledIsReportedBeforeTheConfirmValueIsChecked() {
        // Proves: the disabled check is first: no confirm and no token still yields 503, not 400 or 401.
        Response response = http.post("/admin/fixture/reset", null, Map.of());
        assertEquals(503, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
    }

    @Test
    void publicEndpointsStillWorkWhileAdminIsDisabled() {
        // Proves: disabling admin does not disable the business API or the audit.
        assertEquals(200, http.get("/accounts").status());
        assertEquals(200, http.get("/audit/reconciliation").status());
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
    }
}
`````

## `src/test/java/com/senior/pocketbank/ApiErrorShapeTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * The error contract: every failure has the body {@code {"status":..,"error":"..","message":".."}}, framework errors map to
 * the same shape (malformed JSON is {@code invalid_request}), and the correlation header {@code X-Request-Id} is echoed or
 * generated. Shared default context; no parallel execution.
 */
@Timeout(60)
class ApiErrorShapeTest extends AbstractPocketBankTest {

    /** Asserts the three fields without fixing the error code (framework errors other than 400 pick their own code). */
    private static void assertGenericShape(Response response) {
        assertTrue(response.bodyContains("\"status\":" + response.status()), "status field equals the HTTP status: " + response.body());
        assertTrue(response.bodyContains("\"error\":\""), "error field present: " + response.body());
        assertTrue(response.bodyContains("\"message\":\""), "message field present: " + response.body());
    }

    @Test
    void anApplicationErrorHasStatusErrorAndMessageFieldsAndIsJson() {
        // Proves: the documented body for a business failure, served as JSON.
        Response response = http.get("/accounts/ACC-ZZZ");
        assertErrorShape(response, 404, "unknown_account");
        String contentType = response.header("Content-Type");
        assertNotNull(contentType, "a content type is sent");
        assertTrue(contentType.toLowerCase().contains("json"), "error bodies are JSON: " + contentType);
    }

    @Test
    void malformedJsonGives400InvalidRequest() {
        // Proves: defect 4: an unreadable body is the standard 400 invalid_request, not a framework default page.
        Response truncated = http.post("/transfers", "{\"from\":\"ACC-A\",", Map.of("Idempotency-Key", newKey()));
        assertErrorShape(truncated, 400, "invalid_request");
        Response notJson = http.post("/transfers", "this is not json", Map.of("Idempotency-Key", newKey()));
        assertErrorShape(notJson, 400, "invalid_request");
        assertNothingWritten("after malformed bodies");
    }

    @Test
    void aWrongContentTypeGivesAClientErrorWithTheSameShape() {
        // Proves: a text/plain body is a 4xx (415 or 400) and still carries status/error/message.
        Response response = http.post("/transfers", transferBody(A, B, STANDARD, null),
                Map.of("Idempotency-Key", newKey(), "Content-Type", "text/plain"));
        assertTrue(response.status() >= 400 && response.status() < 500, "a client error, got " + response.status() + " " + response.body());
        assertGenericShape(response);
        assertNothingWritten("after a request with the wrong content type");
    }

    @Test
    void anUnknownPathGives404WithTheStandardShape() {
        // Proves: unmapped paths answer 404 in the same shape (no whitelabel page, no stack trace).
        Response response = http.get("/no/such/endpoint");
        assertEquals(404, response.status(), response.body());
        assertGenericShape(response);
        assertFalse(response.bodyContains("<html"), "no HTML error page: " + response.body());
    }

    @Test
    void aWrongMethodGives405WithTheStandardShape() {
        // Proves: method-not-allowed keeps the error contract on both a read and a write endpoint.
        Response deleteAccounts = http.delete("/accounts");
        assertEquals(405, deleteAccounts.status(), deleteAccounts.body());
        assertGenericShape(deleteAccounts);
        Response getTransfers = http.get("/transfers");
        assertEquals(405, getTransfers.status(), getTransfers.body());
        assertGenericShape(getTransfers);
    }

    @Test
    void theRequestIdFromTheClientIsEchoedOnSuccessAndOnError() {
        // Proves: X-Request-Id correlation: the client's id comes back on a 200 and on a 404.
        Response ok = http.get("/accounts", Map.of("X-Request-Id", "req-shape-12345"));
        assertEquals(200, ok.status(), ok.body());
        assertEquals("req-shape-12345", ok.header("X-Request-Id"), "echoed on success");
        Response error = http.get("/accounts/ACC-ZZZ", Map.of("X-Request-Id", "req-shape-67890"));
        assertEquals(404, error.status(), error.body());
        assertEquals("req-shape-67890", error.header("X-Request-Id"), "echoed on error");
    }

    @Test
    void aRequestIdIsGeneratedWhenTheClientSendsNone() {
        // Proves: every response carries a request id; generated ids are not constant.
        Response first = http.get("/accounts");
        Response second = http.get("/accounts");
        String firstId = first.header("X-Request-Id");
        String secondId = second.header("X-Request-Id");
        assertNotNull(firstId, "a request id is generated");
        assertNotNull(secondId, "a request id is generated");
        assertFalse(firstId.isBlank(), "generated id is not blank");
        assertNotEquals(firstId, secondId, "each request gets its own generated id");
    }

    @Test
    void theStatusFieldMatchesTheHttpStatusForEveryErrorKind() {
        // Proves: body status equals the HTTP status for 400, 404 and 422 and the codes are the documented ones.
        record Case(Response response, int status, String code) {
        }
        List<Case> cases = List.of(
                new Case(transfer("short", A, B, STANDARD), 400, "invalid_request"),
                new Case(http.get("/accounts/ACC-ZZZ"), 404, "unknown_account"),
                new Case(transfer(newKey(), A, B, OPENING + 1), 422, "insufficient_funds"));
        for (Case c : cases) {
            assertErrorShape(c.response(), c.status(), c.code());
            assertEquals(c.status(), JsonText.intField(c.response().body(), "status"), c.response().body());
        }
    }

    @Test
    void aMissingIdempotencyKeyHeaderHasTheStandardShape() {
        // Proves: a framework-detected missing header is mapped to invalid_request in the standard body.
        Response response = http.post("/transfers", transferBody(A, B, STANDARD, null), Map.of());
        assertErrorShape(response, 400, "invalid_request");
    }
}
`````

## `src/test/java/com/senior/pocketbank/DeadlockAndRetryTest.java`

`````java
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
`````

## `src/test/java/com/senior/pocketbank/JdbcTransferContractTest.java`

`````java
package com.senior.pocketbank;

import java.util.EnumSet;
import java.util.Set;

import com.senior.pocketbank.domain.Strategy;

/**
 * The transfer contract against the primary adapter: PostgreSQL through {@code JdbcClient} and {@code TransactionTemplate}
 * ({@code pocketbank.persistence=jdbc}, which is also the default of the shared base context, so this class reuses that one
 * cached application context). Supports all four strategies, including the flawed lab baseline.
 */
class JdbcTransferContractTest extends TransferContractTest {

    @Override
    protected String persistenceName() {
        return "jdbc";
    }

    @Override
    protected Set<Strategy> supportedStrategies() {
        return EnumSet.allOf(Strategy.class);
    }
}
`````

## `src/test/java/com/senior/pocketbank/JpaTransferContractTest.java`

`````java
package com.senior.pocketbank;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.support.AbstractPocketBankTest;

/**
 * The same transfer contract against the comparison adapter: PostgreSQL through JPA/Hibernate
 * ({@code pocketbank.persistence=jpa}). The adapter supports {@code CONDITIONAL_UPDATE}, {@code PESSIMISTIC} and
 * {@code OPTIMISTIC}; {@code UNSAFE_READ_MODIFY_WRITE} must answer 400 {@code unsupported_option}. Own application
 * context, closed after the class so its connection pool does not stay open.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPocketBankTest.ADMIN_TOKEN_PROPERTY,
            AbstractPocketBankTest.LAB_ENABLED,
            "pocketbank.persistence=jpa"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class JpaTransferContractTest extends TransferContractTest {

    @Override
    protected String persistenceName() {
        return "jpa";
    }

    @Override
    protected Set<Strategy> supportedStrategies() {
        return EnumSet.of(Strategy.CONDITIONAL_UPDATE, Strategy.PESSIMISTIC, Strategy.OPTIMISTIC);
    }
}
`````

## `src/test/java/com/senior/pocketbank/LabEndpointsTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.DbTestSupport;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * The lab endpoints, which exist only with {@code pocketbank.lab.enabled=true} (the shared default context): the
 * persistence description, validation of the lab transfer options and the query-plan statement endpoint with its tables
 * dropped and re-seeded through JDBC from the classpath resource {@code db/lab/plan-lab.sql}. Each statement test sets up
 * the state it needs, so the order of the tests does not matter. Shares the schema {@code pocketbank_test}; no parallel
 * execution.
 */
@Timeout(120)
class LabEndpointsTest extends AbstractPocketBankTest {

    private static void dropPlanTables() throws SQLException {
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS plan_entries_noidx");
            statement.execute("DROP TABLE IF EXISTS plan_entries_idx");
        }
    }

    /** Runs every statement of the classpath script (comment lines removed, split on ';') as the application role. */
    private static void seedPlanLab() throws SQLException, IOException {
        String script;
        try (InputStream in = LabEndpointsTest.class.getResourceAsStream("/db/lab/plan-lab.sql")) {
            assertNotNull(in, "db/lab/plan-lab.sql must be on the classpath");
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        StringBuilder withoutComments = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                withoutComments.append(line).append('\n');
            }
        }
        List<String> statements = new ArrayList<>();
        for (String part : withoutComments.toString().split(";")) {
            if (!part.isBlank()) {
                statements.add(part.trim());
            }
        }
        assertTrue(statements.size() >= 4, "the plan-lab script has tables, an index and ANALYZE: " + statements.size());
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    @Test
    void persistenceEndpointDescribesTheJdbcAdapter() {
        // Proves: GET /lab/persistence shape for jdbc: name, all four strategies, no non-transactional mode.
        Response response = http.get("/lab/persistence");
        assertEquals(200, response.status(), response.body());
        assertEquals("jdbc", JsonText.stringField(response.body(), "persistence"), response.body());
        assertTrue(response.bodyContains("\"supportedStrategies\":["), response.body());
        for (String strategy : List.of("CONDITIONAL_UPDATE", "PESSIMISTIC", "OPTIMISTIC", "UNSAFE_READ_MODIFY_WRITE")) {
            assertTrue(response.bodyContains("\"" + strategy + "\""), strategy + " in " + response.body());
        }
        assertTrue(response.bodyContains("\"supportsNonTransactional\":false"), response.body());
    }

    @Test
    void labTransferRejectsUnknownStrategyIsolationLockOrderAndFailAt() {
        // Proves: every enum-valued option is validated: unknown values are 400 invalid_request and nothing is written.
        for (String options : List.of(
                "\"strategy\":\"BOGUS\"",
                "\"strategy\":\"conditional_update\"",
                "\"isolation\":\"READ_UNCOMMITTED\"",
                "\"isolation\":\"BOGUS\"",
                "\"lockOrder\":\"BOGUS\"",
                "\"failAt\":\"BOGUS\"")) {
            Response response = labTransfer(newKey(), A, B, STANDARD, options);
            assertErrorShape(response, 400, "invalid_request");
        }
        assertNothingWritten("after lab transfers with invalid option values");
    }

    @Test
    void labTransferRejectsGapMsOutsideZeroToTwoThousandOrNotANumber() {
        // Proves: gapMs is range checked (0..2000) so the lab cannot be used to hold locks for long; 1 is accepted.
        for (String options : List.of("\"gapMs\":-1", "\"gapMs\":2001", "\"gapMs\":\"abc\"", "\"gapMs\":999999")) {
            Response response = labTransfer(newKey(), A, B, STANDARD, options);
            assertErrorShape(response, 400, "invalid_request");
        }
        assertNothingWritten("after lab transfers with invalid gapMs");
        Response accepted = labTransfer(newKey(), A, B, STANDARD, labOptions(null, null, null, 1, null));
        assertEquals(201, accepted.status(), accepted.body());
    }

    @Test
    void labTransferEchoesTheEffectiveOptions() {
        // Proves: the response carries strategy, isolation and lockOrder, defaults included.
        Response defaults = labTransfer(newKey(), A, B, STANDARD, null);
        assertEquals(201, defaults.status(), defaults.body());
        assertEquals("CONDITIONAL_UPDATE", JsonText.stringField(defaults.body(), "strategy"), defaults.body());
        assertEquals("READ_COMMITTED", JsonText.stringField(defaults.body(), "isolation"), defaults.body());
        assertEquals("ID", JsonText.stringField(defaults.body(), "lockOrder"), defaults.body());
        Response explicit = labTransfer(newKey(), B, A, STANDARD, labOptions("PESSIMISTIC", "REPEATABLE_READ", "REQUEST", 0, null));
        assertEquals(201, explicit.status(), explicit.body());
        assertEquals("PESSIMISTIC", JsonText.stringField(explicit.body(), "strategy"), explicit.body());
        assertEquals("REPEATABLE_READ", JsonText.stringField(explicit.body(), "isolation"), explicit.body());
        assertEquals("REQUEST", JsonText.stringField(explicit.body(), "lockOrder"), explicit.body());
    }

    @Test
    void nonTransactionalModeIsRefusedByTheJdbcAdapter() {
        // Proves: transactional=false is Mongo only: the JDBC adapter answers 400 unsupported_option and writes nothing.
        Response response = labTransfer(newKey(), A, B, STANDARD, "\"transactional\":false");
        assertErrorShape(response, 400, "unsupported_option");
        assertNothingWritten("after a refused non-transactional request");
    }

    @Test
    void unsafeStrategyWorksForASingleUncontendedTransfer() {
        // Proves: the flawed baseline is only flawed under concurrency: alone it moves the right amounts and reconciles.
        Response response = labTransfer(newKey(), A, B, STANDARD, labOptions("UNSAFE_READ_MODIFY_WRITE", null, null, null, null));
        assertEquals(201, response.status(), response.body());
        assertEquals(OPENING - STANDARD, balance(A), "debit applied");
        assertEquals(OPENING + STANDARD, balance(B), "credit applied");
        assertReconciled("after one uncontended unsafe transfer", 2 * OPENING);
    }

    @Test
    void statementEndpointAnswers404PlanLabNotSeededWhenThePlanTablesAreMissing() throws Exception {
        // Proves: a clean 404 plan_lab_not_seeded (not a 500 with SQL text) when the plan-lab tables do not exist.
        dropPlanTables();
        Response response = http.get("/lab/statement?account=PL-0007&variant=indexed&limit=20");
        assertErrorShape(response, 404, "plan_lab_not_seeded");
        Response unindexed = http.get("/lab/statement?account=PL-0007&variant=unindexed&limit=20");
        assertErrorShape(unindexed, 404, "plan_lab_not_seeded");
    }

    @Test
    void indexedAndUnindexedStatementsReturnTheSameRowCountForTheSameAccount() throws Exception {
        // Proves: after seeding, both variants read the same data: equal row counts, positive server time, echoed variant.
        dropPlanTables();
        seedPlanLab();
        Response indexed = http.get("/lab/statement?account=PL-0007&variant=indexed&limit=20");
        Response unindexed = http.get("/lab/statement?account=PL-0007&variant=unindexed&limit=20");
        assertEquals(200, indexed.status(), indexed.body());
        assertEquals(200, unindexed.status(), unindexed.body());
        assertEquals("indexed", JsonText.stringField(indexed.body(), "variant"), indexed.body());
        assertEquals("unindexed", JsonText.stringField(unindexed.body(), "variant"), unindexed.body());
        assertEquals("PL-0007", JsonText.stringField(indexed.body(), "account"), indexed.body());
        assertEquals(JsonText.intField(indexed.body(), "rows"), JsonText.intField(unindexed.body(), "rows"),
                "the index changes the plan, never the result");
        assertEquals(20, JsonText.intField(indexed.body(), "rows"), "100 rows per account, limit 20: " + indexed.body());
        assertTrue(JsonText.longField(indexed.body(), "serverNanos") > 0, "serverNanos must be positive: " + indexed.body());
        assertTrue(JsonText.longField(unindexed.body(), "serverNanos") > 0, "serverNanos must be positive: " + unindexed.body());
    }

    @Test
    void statementEndpointValidatesItsParameters() throws Exception {
        // Proves: unknown variant, bad limit and missing account are 400 invalid_request.
        dropPlanTables();
        seedPlanLab();
        for (String query : List.of(
                "account=PL-0007&variant=bogus&limit=20",
                "account=PL-0007&variant=indexed&limit=0",
                "account=PL-0007&variant=indexed&limit=abc",
                "variant=indexed&limit=20")) {
            Response response = http.get("/lab/statement?" + query);
            assertErrorShape(response, 400, "invalid_request");
        }
    }
}
`````

## `src/test/java/com/senior/pocketbank/MongoTransferContractTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * The transfer contract against the MongoDB replica-set variant ({@code pocketbank.persistence=mongo}). The whole Mongo
 * stack is UNVERIFIED.
 *
 * <p>This class is OPT-IN: it is SKIPPED (reported as skipped by JUnit, never counted as passed) when the environment
 * variable {@code POCKETBANK_TEST_MONGO_PASSWORD} is absent or empty. When it is present, its value is handed to the
 * application as {@code PB_MONGO_ROOT_PASSWORD}; optional {@code POCKETBANK_TEST_MONGO_URI} and
 * {@code POCKETBANK_TEST_MONGO_DATABASE} replace the default client URI and database. The Mongo adapter supports {@code CONDITIONAL_UPDATE} and {@code OPTIMISTIC} only, reports isolation as
 * {@code SNAPSHOT}, and may legitimately answer 503 under extreme contention (transient transaction labels exhausted).
 * The PostgreSQL schema is still needed because the application starts its shared datasource.
 */
@EnabledIfEnvironmentVariable(named = "POCKETBANK_TEST_MONGO_PASSWORD", matches = ".+")
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPocketBankTest.ADMIN_TOKEN_PROPERTY,
            AbstractPocketBankTest.LAB_ENABLED,
            "pocketbank.persistence=mongo"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MongoTransferContractTest extends TransferContractTest {

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        // MongoConfig reads the password through the placeholder ${PB_MONGO_ROOT_PASSWORD:}, which Spring resolves from
        // the environment or from a registered property of that exact name (never from the URI).
        registry.add("PB_MONGO_ROOT_PASSWORD", () -> System.getenv("POCKETBANK_TEST_MONGO_PASSWORD"));
        String database = System.getenv("POCKETBANK_TEST_MONGO_DATABASE");
        if (database != null && !database.isBlank()) {
            registry.add("pocketbank.mongo.database", () -> database);
        }
        String uri = System.getenv("POCKETBANK_TEST_MONGO_URI");
        if (uri != null && !uri.isBlank()) {
            registry.add("pocketbank.mongo.uri", () -> uri);
        }
    }

    @Override
    protected String persistenceName() {
        return "mongo";
    }

    @Override
    protected Set<Strategy> supportedStrategies() {
        return EnumSet.of(Strategy.CONDITIONAL_UPDATE, Strategy.OPTIMISTIC);
    }

    @Override
    protected boolean tolerateTransientRefusals() {
        return true;
    }

    @Override
    protected String isolationEcho(String requested) {
        return "SNAPSHOT";
    }

    @Test
    void nonTransactionalFailureAfterDebitLeavesTheDebitAndReconciliationReportsIt() {
        // Proves: the documented difference: without a session the debit stays and only reconciliation notices (INV-TOTAL).
        Response response = labTransfer(newKey(), A, B, STANDARD, "\"transactional\":false,\"failAt\":\"AFTER_DEBIT\"");
        assertEquals(500, response.status(), response.body());
        assertEquals(OPENING - STANDARD, balance(A), "the debit of the non-transactional run stays");
        assertEquals(OPENING, balance(B), "the credit never ran");
        String top = JsonText.withoutArray(reconciliation().body(), "accounts");
        assertFalse(JsonText.boolField(top, "totalOk"), "INV-TOTAL must be reported as broken: " + top);
    }
}
`````

## `src/test/java/com/senior/pocketbank/ReconciliationTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.DbTestSupport;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * The reconciliation is the auditor's view: it must notice damage that the database constraints do not forbid. The damage is
 * created by direct JDBC as the application role (UPDATE of balances is allowed, UPDATE/DELETE of the ledger is not).
 * Shares the schema {@code pocketbank_test}; the shared base resets the fixture (and so the damage) before each test.
 */
@Timeout(60)
class ReconciliationTest extends AbstractPocketBankTest {

    private static void execute(String sql) throws SQLException {
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    @Test
    void aHealthyFixtureReconcilesWithNoLedgerEntries() {
        // Proves: the reference state: ok, totalOk, total 2000000, no ledger entry, no unpaired transfer.
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertTrue(JsonText.boolField(top, "ok"), body);
        assertTrue(JsonText.boolField(top, "totalOk"), body);
        assertEquals(2 * OPENING, JsonText.longField(top, "totalBalanceMinor"), "INV-TOTAL sum of balances");
        assertEquals(2 * OPENING, JsonText.longField(top, "totalOpeningMinor"), "INV-TOTAL sum of opening balances");
        assertEquals(0L, JsonText.longField(top, "ledgerEntries"), body);
        assertEquals(0L, JsonText.longField(top, "unpairedTransfers"), body);
    }

    @Test
    void afterSeveralTransfersTheLedgerCountAndEveryAccountStayConsistent() {
        // Proves: INV-LEDGER arithmetic: opening + credits - debits = balance, three transfers, six ledger entries.
        for (int i = 0; i < 3; i++) {
            assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        }
        assertEquals(201, transfer(newKey(), B, A, 20_000L).status());
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertTrue(JsonText.boolField(top, "ok"), body);
        assertEquals(8L, JsonText.longField(top, "ledgerEntries"), "four transfers are eight ledger entries");
        String accountA = accountRecon(body, A);
        assertEquals(OPENING, JsonText.longField(accountA, "openingMinor"), accountA);
        assertEquals(20_000L, JsonText.longField(accountA, "creditsMinor"), accountA);
        assertEquals(150_000L, JsonText.longField(accountA, "debitsMinor"), accountA);
        assertEquals(870_000L, JsonText.longField(accountA, "expectedMinor"), accountA);
        assertEquals(870_000L, JsonText.longField(accountA, "balanceMinor"), accountA);
        assertTrue(JsonText.boolField(accountA, "ok"), accountA);
    }

    @Test
    void aCorruptedBalanceIsReportedForThatAccountAndForTheTotal() throws Exception {
        // Proves: direct tampering with a balance is noticed: that account ok=false, totalOk=false, the other account stays ok.
        execute("UPDATE accounts SET balance_minor = balance_minor + 7 WHERE id = 'ACC-A'");
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertFalse(JsonText.boolField(top, "ok"), "overall ok must be false: " + body);
        assertFalse(JsonText.boolField(top, "totalOk"), "INV-TOTAL must be reported broken: " + body);
        assertEquals(2 * OPENING + 7, JsonText.longField(top, "totalBalanceMinor"), body);
        String corrupted = accountRecon(body, A);
        assertFalse(JsonText.boolField(corrupted, "ok"), corrupted);
        assertEquals(OPENING + 7, JsonText.longField(corrupted, "balanceMinor"), corrupted);
        assertEquals(OPENING, JsonText.longField(corrupted, "expectedMinor"), "the ledger-derived balance is the truth: " + corrupted);
        assertTrue(JsonText.boolField(accountRecon(body, B), "ok"), "the untouched account stays ok");
    }

    @Test
    void moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts() throws Exception {
        // Proves: the total alone is not enough: a silent move keeps INV-TOTAL but INV-LEDGER fails for both accounts.
        try (Connection connection = DbTestSupport.connect()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("UPDATE accounts SET balance_minor = balance_minor - 100 WHERE id = 'ACC-A'");
                statement.execute("UPDATE accounts SET balance_minor = balance_minor + 100 WHERE id = 'ACC-B'");
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertTrue(JsonText.boolField(top, "totalOk"), "the sum is unchanged: " + body);
        assertFalse(JsonText.boolField(top, "ok"), "but the ledger disagrees: " + body);
        assertFalse(JsonText.boolField(accountRecon(body, A), "ok"), body);
        assertFalse(JsonText.boolField(accountRecon(body, B), "ok"), body);
    }

    @Test
    void ledgerRowsCannotBeDeletedToHideACorruption() throws Exception {
        // Proves: INV-IMMUTABLE protects the evidence: the DELETE is rejected (P0001) and the reconciliation still sees the entries.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        SQLException e = assertThrows(SQLException.class, () -> execute("DELETE FROM ledger_entries"));
        assertEquals("P0001", e.getSQLState(), "the append-only trigger rejects the delete: " + e.getMessage());
        assertEquals(2L, JsonText.longField(JsonText.withoutArray(reconciliation().body(), "accounts"), "ledgerEntries"),
                "both ledger entries survived");
        assertReconciled("after a rejected ledger delete", 2 * OPENING);
    }

    @Test
    void aTransferWithOnlyADebitEntryIsReportedAsUnpaired() throws Exception {
        // Proves: INV-PAIRED: a transfer written by hand with one DEBIT and no CREDIT shows as unpairedTransfers = 1.
        execute("INSERT INTO transfers (id, idempotency_key, from_account, to_account, amount_minor, created_at)"
                + " VALUES (gen_random_uuid(), 'recon-direct-0001', 'ACC-A', 'ACC-B', 100, now())");
        execute("INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at)"
                + " VALUES ((SELECT id FROM transfers WHERE idempotency_key = 'recon-direct-0001'), 'ACC-A', 'DEBIT', 100,"
                + " 999900, now())");
        execute("UPDATE accounts SET balance_minor = 999900 WHERE id = 'ACC-A'");
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertEquals(1L, JsonText.longField(top, "unpairedTransfers"), "one transfer lacks its CREDIT: " + body);
        assertEquals(1L, JsonText.longField(top, "ledgerEntries"), body);
        assertFalse(JsonText.boolField(top, "ok"), "an unpaired transfer must fail the reconciliation: " + body);
        assertFalse(JsonText.boolField(top, "totalOk"), "the missing credit also breaks INV-TOTAL: " + body);
        assertTrue(JsonText.boolField(accountRecon(body, A), "ok"), "ACC-A itself is consistent with its own ledger");
    }

    @Test
    void reconciliationContainsEveryDocumentedFieldAtTopLevelAndPerAccount() {
        // Proves: the shape of the audit response (brief section 4).
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        Response response = reconciliation();
        for (String field : List.of("ok", "totalBalanceMinor", "totalOpeningMinor", "totalOk", "ledgerEntries",
                "unpairedTransfers", "accounts")) {
            assertTrue(response.bodyContains("\"" + field + "\":"), "top-level field " + field + " in " + response.body());
        }
        List<String> accounts = JsonText.arrayObjects(response.body(), "accounts");
        assertEquals(2, accounts.size(), response.body());
        for (String account : accounts) {
            for (String field : List.of("id", "balanceMinor", "openingMinor", "creditsMinor", "debitsMinor", "expectedMinor", "ok")) {
                assertTrue(account.contains("\"" + field + "\":"), "account field " + field + " in " + account);
            }
        }
    }

    @Test
    void reconciliationIsReadOnlyAndRepeatable() {
        // Proves: auditing changes nothing: two calls return the same body.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        String first = reconciliation().body();
        String second = reconciliation().body();
        assertEquals(first, second, "a read-only audit is repeatable");
    }
}
`````

## `src/test/java/com/senior/pocketbank/RetryExhaustionTest.java`

`````java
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
`````

## `src/test/java/com/senior/pocketbank/SchemaConstraintsTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.DbTestSupport;

/**
 * The database itself must refuse impossible states, whatever the application code does. Everything here goes straight
 * through JDBC as the application role against the real PostgreSQL (schema {@code pocketbank_test}); these tests share that
 * schema with every other test class and must not run in parallel. The shared base resets the fixture before each test
 * (the reset truncates ledger and transfers), so rows inserted here never leak into the next test.
 */
@Timeout(60)
class SchemaConstraintsTest extends AbstractPocketBankTest {

    private static final String CHECK_VIOLATION = "23514";
    private static final String FK_VIOLATION = "23503";
    private static final String UNIQUE_VIOLATION = "23505";
    private static final String RAISE_EXCEPTION = "P0001";

    private static final String INSERT_TRANSFER_PREFIX =
            "INSERT INTO transfers (id, idempotency_key, from_account, to_account, amount_minor, created_at) VALUES ";

    /** Executes one statement on a fresh auto-commit connection and returns the SQLSTATE of the failure; fails when it succeeds. */
    private static SQLException expectFailure(String sql) throws SQLException {
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            return e;
        }
        return fail("expected the statement to be rejected by the database: " + sql);
    }

    private static void execute(String sql) throws SQLException {
        try (Connection connection = DbTestSupport.connect(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static long queryLong(String sql) throws SQLException {
        try (Connection connection = DbTestSupport.connect();
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(sql)) {
            assertTrue(rows.next(), "no row for: " + sql);
            return rows.getLong(1);
        }
    }

    private static String insertTransferSql(String key, String from, String to, long amount) {
        return INSERT_TRANSFER_PREFIX + "(gen_random_uuid(), '" + key + "', '" + from + "', '" + to + "', " + amount + ", now())";
    }

    /** Inserts a valid transfer ACC-A to ACC-B and returns nothing; its id is looked up by key where needed. */
    private static void insertValidTransfer(String key) throws SQLException {
        execute(insertTransferSql(key, A, B, 100));
    }

    private static String insertLedgerSql(String key, String account, String direction, long amount, long balanceAfter) {
        return "INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at)"
                + " VALUES ((SELECT id FROM transfers WHERE idempotency_key = '" + key + "'), '" + account + "', '"
                + direction + "', " + amount + ", " + balanceAfter + ", now())";
    }

    private static void insertValidPair(String key) throws SQLException {
        insertValidTransfer(key);
        execute(insertLedgerSql(key, A, "DEBIT", 100, 999_900));
        execute(insertLedgerSql(key, B, "CREDIT", 100, 1_000_100));
    }

    @Test
    void negativeBalanceIsRejectedByTheCheckConstraint() throws Exception {
        // Proves: INV-NONNEG is a CHECK in the database, not only application logic.
        SQLException e = expectFailure("UPDATE accounts SET balance_minor = -1 WHERE id = 'ACC-A'");
        assertEquals(CHECK_VIOLATION, e.getSQLState(), "negative balance must violate a CHECK: " + e.getMessage());
        assertEquals(OPENING, queryLong("SELECT balance_minor FROM accounts WHERE id = 'ACC-A'"), "balance unchanged");
        SQLException opening = expectFailure("UPDATE accounts SET opening_minor = -1 WHERE id = 'ACC-A'");
        assertEquals(CHECK_VIOLATION, opening.getSQLState(), "negative opening balance must violate a CHECK");
    }

    @Test
    void zeroAndNegativeTransferAmountsAreRejected() throws Exception {
        // Proves: transfers.amount_minor > 0 is a CHECK.
        assertEquals(CHECK_VIOLATION, expectFailure(insertTransferSql("schema-zero-0001", A, B, 0)).getSQLState());
        assertEquals(CHECK_VIOLATION, expectFailure(insertTransferSql("schema-neg-00001", A, B, -5)).getSQLState());
        assertEquals(0L, queryLong("SELECT count(*) FROM transfers"), "nothing was inserted");
    }

    @Test
    void transferFromAnAccountToItselfIsRejected() throws Exception {
        // Proves: check (from_account <> to_account) at table level.
        SQLException e = expectFailure(insertTransferSql("schema-same-0001", A, A, 100));
        assertEquals(CHECK_VIOLATION, e.getSQLState(), e.getMessage());
    }

    @Test
    void transferToOrFromAnUnknownAccountIsRejectedByTheForeignKey() throws Exception {
        // Proves: both account columns of transfers reference accounts(id).
        assertEquals(FK_VIOLATION, expectFailure(insertTransferSql("schema-fk-000001", A, "ACC-NOPE", 100)).getSQLState());
        assertEquals(FK_VIOLATION, expectFailure(insertTransferSql("schema-fk-000002", "ACC-NOPE", B, 100)).getSQLState());
        assertEquals(0L, queryLong("SELECT count(*) FROM transfers"), "nothing was inserted");
    }

    @Test
    void ledgerEntryForAnUnknownTransferOrAccountIsRejectedByTheForeignKey() throws Exception {
        // Proves: ledger_entries reference both transfers(id) and accounts(id).
        SQLException noTransfer = expectFailure("INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor,"
                + " balance_after_minor, created_at) VALUES (gen_random_uuid(), 'ACC-A', 'DEBIT', 100, 999900, now())");
        assertEquals(FK_VIOLATION, noTransfer.getSQLState(), noTransfer.getMessage());
        insertValidTransfer("schema-fk-000003");
        SQLException noAccount = expectFailure(insertLedgerSql("schema-fk-000003", "ACC-NOPE", "DEBIT", 100, 0));
        assertEquals(FK_VIOLATION, noAccount.getSQLState(), noAccount.getMessage());
    }

    @Test
    void duplicateIdempotencyKeyIsRejectedByTheUniqueConstraint() throws Exception {
        // Proves: INV-ONCE has a database backstop: transfers.idempotency_key is UNIQUE.
        insertValidTransfer("schema-dup-00001");
        SQLException e = expectFailure(insertTransferSql("schema-dup-00001", B, A, 200));
        assertEquals(UNIQUE_VIOLATION, e.getSQLState(), e.getMessage());
        assertEquals(1L, queryLong("SELECT count(*) FROM transfers"), "only the first insert exists");
    }

    @Test
    void secondEntryOfTheSameDirectionForOneTransferIsRejected() throws Exception {
        // Proves: unique (transfer_id, direction): one DEBIT and one CREDIT per transfer at most (INV-PAIRED backstop).
        insertValidTransfer("schema-dir-00001");
        execute(insertLedgerSql("schema-dir-00001", A, "DEBIT", 100, 999_900));
        SQLException twice = expectFailure(insertLedgerSql("schema-dir-00001", A, "DEBIT", 100, 999_800));
        assertEquals(UNIQUE_VIOLATION, twice.getSQLState(), twice.getMessage());
        execute(insertLedgerSql("schema-dir-00001", B, "CREDIT", 100, 1_000_100));
        assertEquals(2L, queryLong("SELECT count(*) FROM ledger_entries"), "one DEBIT and one CREDIT");
    }

    @Test
    void ledgerDirectionAmountAndBalanceAfterAreChecked() throws Exception {
        // Proves: CHECKs on ledger_entries: direction in (DEBIT, CREDIT), amount > 0, balance_after >= 0.
        insertValidTransfer("schema-chk-00001");
        assertEquals(CHECK_VIOLATION, expectFailure(insertLedgerSql("schema-chk-00001", A, "SIDEWAYS", 100, 1)).getSQLState());
        assertEquals(CHECK_VIOLATION, expectFailure(insertLedgerSql("schema-chk-00001", A, "DEBIT", 0, 1)).getSQLState());
        assertEquals(CHECK_VIOLATION, expectFailure(insertLedgerSql("schema-chk-00001", A, "DEBIT", 100, -1)).getSQLState());
        assertEquals(0L, queryLong("SELECT count(*) FROM ledger_entries"), "nothing was inserted");
    }

    @Test
    void accountIdPatternRejectsBadCharactersAndLengthButAcceptsAValidId() throws Exception {
        // Proves: accounts.id ~ '^[A-Za-z0-9-]{1,32}$' is a CHECK.
        String insert = "INSERT INTO accounts (id, holder, balance_minor, opening_minor, updated_at) VALUES ('%s', 'Test', 0, 0, now())";
        for (String bad : new String[] {"ACC_X", "ACC X", "ACC.X", "", "A".repeat(33)}) {
            SQLException e = expectFailure(String.format(insert, bad));
            assertEquals(CHECK_VIOLATION, e.getSQLState(), "id '" + bad + "' must be rejected: " + e.getMessage());
        }
        execute(String.format(insert, "ACC-Z9"));
        execute(String.format(insert, "A".repeat(32)));
        assertEquals(2L, queryLong("SELECT count(*) FROM accounts WHERE id IN ('ACC-Z9', '" + "A".repeat(32) + "')"));
        execute("DELETE FROM accounts WHERE id IN ('ACC-Z9', '" + "A".repeat(32) + "')");
    }

    @Test
    void accountCurrencyMustBeInr() throws Exception {
        // Proves: the single-currency rule is a CHECK (currency = 'INR').
        SQLException e = expectFailure("INSERT INTO accounts (id, holder, currency, balance_minor, opening_minor, updated_at)"
                + " VALUES ('ACC-USD', 'Test', 'USD', 0, 0, now())");
        assertEquals(CHECK_VIOLATION, e.getSQLState(), e.getMessage());
    }

    @Test
    void ledgerEntriesRejectUpdateAndDeleteWithTheAppendOnlyTrigger() throws Exception {
        // Proves: INV-IMMUTABLE for ledger_entries: the trigger raises SQLSTATE P0001 and the row stays as it was.
        insertValidPair("schema-trg-00001");
        SQLException update = expectFailure("UPDATE ledger_entries SET amount_minor = amount_minor + 1");
        assertEquals(RAISE_EXCEPTION, update.getSQLState(), update.getMessage());
        assertTrue(update.getMessage().contains("append-only"), "the message names the rule: " + update.getMessage());
        SQLException delete = expectFailure("DELETE FROM ledger_entries");
        assertEquals(RAISE_EXCEPTION, delete.getSQLState(), delete.getMessage());
        assertEquals(2L, queryLong("SELECT count(*) FROM ledger_entries"), "both entries survived");
        assertEquals(200L, queryLong("SELECT sum(amount_minor) FROM ledger_entries"), "amounts are unchanged");
    }

    @Test
    void transfersRejectUpdateAndDeleteWithTheAppendOnlyTrigger() throws Exception {
        // Proves: INV-IMMUTABLE for transfers: the same trigger guards the transfers table.
        insertValidTransfer("schema-trg-00002");
        SQLException update = expectFailure("UPDATE transfers SET amount_minor = 999");
        assertEquals(RAISE_EXCEPTION, update.getSQLState(), update.getMessage());
        SQLException delete = expectFailure("DELETE FROM transfers");
        assertEquals(RAISE_EXCEPTION, delete.getSQLState(), delete.getMessage());
        assertEquals(1L, queryLong("SELECT count(*) FROM transfers"), "the transfer survived");
        assertEquals(100L, queryLong("SELECT amount_minor FROM transfers"), "the amount is unchanged");
    }

    @Test
    void truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction() throws Exception {
        // Proves: the honest limit (defect 11): the row trigger does not fire for TRUNCATE; shown inside a rolled-back transaction.
        insertValidPair("schema-trc-00001");
        try (Connection connection = DbTestSupport.connect()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("TRUNCATE ledger_entries, transfers");
                try (ResultSet rows = statement.executeQuery("SELECT count(*) FROM ledger_entries")) {
                    assertTrue(rows.next());
                    assertEquals(0L, rows.getLong(1), "TRUNCATE is not blocked by the append-only trigger");
                }
            } finally {
                connection.rollback();
            }
        }
        assertEquals(2L, queryLong("SELECT count(*) FROM ledger_entries"), "the rollback restored the ledger entries");
        assertEquals(1L, queryLong("SELECT count(*) FROM transfers"), "the rollback restored the transfer");
    }

    @Test
    void theApplicationRoleIsNotASuperuser() throws Exception {
        // Proves: least privilege: pocketbank_app can neither bypass constraints nor read other databases' roles as a superuser.
        try (Connection connection = DbTestSupport.connect();
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(
                        "SELECT current_user, rolsuper, rolcreaterole, rolcreatedb FROM pg_roles WHERE rolname = current_user")) {
            assertTrue(rows.next(), "the current role is listed in pg_roles");
            assertEquals(DbTestSupport.USERNAME, rows.getString(1), "the tests log in as the application role");
            assertFalse(rows.getBoolean(2), "the application role must not be a superuser");
            assertFalse(rows.getBoolean(3), "the application role must not create roles");
            assertFalse(rows.getBoolean(4), "the application role must not create databases");
        }
    }

    @Test
    void labJointHasNoPerRowCheckSoTheWriteSkewProbeCanGoNegative() throws Exception {
        // Proves: lab_joint deliberately lacks the CHECK (the write-skew demonstration needs it); the rows are cleaned here.
        try {
            execute("INSERT INTO lab_joint (id, balance_minor) VALUES ('SCHEMA-NEG', -50)");
            assertEquals(-50L, queryLong("SELECT balance_minor FROM lab_joint WHERE id = 'SCHEMA-NEG'"));
        } finally {
            execute("DELETE FROM lab_joint WHERE id = 'SCHEMA-NEG'");
        }
        assertEquals(0L, queryLong("SELECT count(*) FROM lab_joint WHERE id = 'SCHEMA-NEG'"));
    }

    @Test
    void theFixtureRowsExistWithTheOpeningBalanceAndAVersion() throws Exception {
        // Proves: the reset fixture matches the schema defaults: two accounts, balance equals opening, version column present.
        assertEquals(2L, queryLong("SELECT count(*) FROM accounts"));
        try (Connection connection = DbTestSupport.connect();
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT id, holder, currency, balance_minor, opening_minor, version"
                        + " FROM accounts ORDER BY id")) {
            assertTrue(rows.next());
            assertEquals(A, rows.getString("id"));
            assertNotNull(rows.getString("holder"));
            assertEquals("INR", rows.getString("currency"));
            assertEquals(OPENING, rows.getLong("balance_minor"));
            assertEquals(OPENING, rows.getLong("opening_minor"));
            assertTrue(rows.getLong("version") >= 0);
        }
    }
}
`````

## `src/test/java/com/senior/pocketbank/SecureDefaultsTest.java`

`````java
package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.DbTestSupport;
import com.senior.pocketbank.support.HttpSupport.Response;

/**
 * The secure defaults, on a context with lab mode OFF: lab endpoints do not exist, only {@code health} and {@code metrics}
 * are exposed by the actuator, the server is bound to loopback and error bodies leak nothing internal. The startup checks
 * start extra application contexts (no web server) through {@link SpringApplicationBuilder} and expect the flawed lab
 * choices to be refused with an {@link IllegalStateException} unless lab mode is on. Shares the schema
 * {@code pocketbank_test}; no parallel execution. Own context, closed after the class.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPocketBankTest.ADMIN_TOKEN_PROPERTY,
            "pocketbank.lab.enabled=false",
            "pocketbank.persistence=jdbc"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class SecureDefaultsTest extends AbstractPocketBankTest {

    @Value("${server.address}")
    private String serverAddress;

    @Autowired
    private ApplicationContext context;

    /**
     * Command-line arguments of a second, web-less application context that talks to the same TEST database (schema
     * {@code pocketbank_test}, never {@code pocketbank}). Every override is a {@code --key=value} argument, which has the
     * HIGHEST precedence: {@code SpringApplicationBuilder.properties(...)} would only set DEFAULT properties (lowest
     * precedence), so {@code application.properties} would silently win and a flawed choice would never reach the check.
     * Each key must appear once (two arguments with the same name are joined into one comma separated value).
     */
    private static String[] standaloneArguments(String... extra) {
        String[] fixed = {
            "spring.main.banner-mode=off",
            "spring.datasource.url=" + DbTestSupport.jdbcUrl(),
            "spring.datasource.username=" + DbTestSupport.USERNAME,
            "spring.datasource.password=" + DbTestSupport.password(),
            "pocketbank.admin.token=",
        };
        String[] all = new String[fixed.length + extra.length];
        System.arraycopy(fixed, 0, all, 0, fixed.length);
        System.arraycopy(extra, 0, all, fixed.length, extra.length);
        for (int i = 0; i < all.length; i++) {
            all[i] = "--" + all[i];
        }
        return all;
    }

    private static ConfigurableApplicationContext start(String... extra) {
        return new SpringApplicationBuilder(PocketBankApplication.class)
                .web(WebApplicationType.NONE)
                .run(standaloneArguments(extra));
    }

    /** The IllegalStateException somewhere in the cause chain of a startup failure (the failure is wrapped by Spring). */
    private static IllegalStateException illegalState(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof IllegalStateException e && e.getMessage() != null
                    && e.getMessage().toLowerCase(Locale.ROOT).contains("lab")) {
                return e;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        throw new AssertionError("no IllegalStateException about lab mode in the cause chain of " + failure, failure);
    }

    @Test
    void labEndpointsAnswer404WhenLabModeIsOff() {
        // Proves: lab endpoints do not exist without pocketbank.lab.enabled=true (LabDisabledController answers 404 not_found for every method on /lab/**).
        for (String path : List.of("/lab/persistence", "/lab/statement?account=PL-0007&variant=indexed",
                "/lab/isolation-probe?scenario=write-skew&isolation=SERIALIZABLE")) {
            Response response = http.get(path);
            assertEquals(404, response.status(), path + " -> " + response.body());
        }
        Response post = http.post("/lab/transfers", transferBody(A, B, STANDARD, null), Map.of("Idempotency-Key", newKey()));
        assertEquals(404, post.status(), "POST /lab/transfers -> " + post.body());
        assertEquals(OPENING, balance(A), "the 404 did not move money");
    }

    @Test
    void theProductionEndpointIgnoresOrRefusesLabOptions() {
        // Proves: the production endpoint never runs the unsafe strategy or a gap: either 400, or a normal fast, correct transfer.
        // Warm-up: one plain transfer with another key, so the timed call below does not include the cold first request
        // (class loading, connection use, JSON mapping). The fixture is reset before each test, so the balances stay known.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status(), "the warm-up transfer must work");
        String body = transferBody(A, B, STANDARD, labOptions("UNSAFE_READ_MODIFY_WRITE", null, "REQUEST", 2000, "AFTER_DEBIT"));
        long start = System.nanoTime();
        Response response = http.post("/transfers", body, Map.of("Idempotency-Key", newKey()));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertTrue(elapsedMs < 1_900, "a gapMs of 2000 must not be honoured by the production endpoint, took " + elapsedMs + " ms");
        assertTrue(response.status() == 400 || response.status() == 201,
                "either refused (400) or executed as a plain transfer (201): " + response.status() + " " + response.body());
        assertFalse(response.bodyContains("injected_failure"), "failAt must not be honoured: " + response.body());
        if (response.status() == 201) {
            assertFalse(response.bodyContains("UNSAFE_READ_MODIFY_WRITE"),
                    "an executed production transfer must not report the unsafe strategy: " + response.body());
        }
        // The warm-up moved STANDARD once; a 201 of the timed call moved it a second time; a 400 moved nothing.
        long moved = STANDARD * (response.status() == 201 ? 2 : 1);
        assertEquals(OPENING - moved, balance(A), "only plain transfers moved money from ACC-A");
        assertEquals(OPENING + moved, balance(B), "only plain transfers moved money to ACC-B");
        assertReconciled("after lab options were sent to the production endpoint", 2 * OPENING);
    }

    @Test
    void unsafeStrategyAsDefaultFailsStartupWhileLabModeIsOff() {
        // Proves: defect 9: pocketbank.transfer.strategy=UNSAFE_READ_MODIFY_WRITE is refused without lab mode.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("pocketbank.lab.enabled=false", "pocketbank.transfer.strategy=UNSAFE_READ_MODIFY_WRITE").close());
        assertNotNull(illegalState(failure));
    }

    @Test
    void lockOrderRequestAsDefaultFailsStartupWhileLabModeIsOff() {
        // Proves: defect 9: pocketbank.transfer.lock-order=REQUEST (the deadlock-prone order) is refused without lab mode.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("pocketbank.lab.enabled=false", "pocketbank.transfer.lock-order=REQUEST").close());
        assertNotNull(illegalState(failure));
    }

    @Test
    void theSameFlawedDefaultsStartWhenLabModeIsOn() {
        // Proves: the refusal is about lab mode only: with pocketbank.lab.enabled=true the same properties are accepted.
        // The override really reaches the application (command-line arguments): the effective values are read back.
        ConfigurableApplicationContext started = start("pocketbank.lab.enabled=true",
                "pocketbank.transfer.strategy=UNSAFE_READ_MODIFY_WRITE", "pocketbank.transfer.lock-order=REQUEST");
        try {
            assertTrue(started.isActive(), "the lab-mode context must start");
            assertEquals("true", started.getEnvironment().getProperty("pocketbank.lab.enabled"));
            assertEquals("UNSAFE_READ_MODIFY_WRITE", started.getEnvironment().getProperty("pocketbank.transfer.strategy"));
            assertEquals("REQUEST", started.getEnvironment().getProperty("pocketbank.transfer.lock-order"));
        } finally {
            started.close();
        }
    }

    @Test
    void anInvalidPersistenceValueFailsStartup() {
        // Proves: pocketbank.persistence must be jdbc, jpa or mongo; anything else stops the application at startup.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("pocketbank.lab.enabled=false", "pocketbank.persistence=oracle").close());
        boolean found = false;
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof IllegalStateException) {
                found = true;
                break;
            }
        }
        assertTrue(found, "an IllegalStateException is expected somewhere in the cause chain: " + failure);
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        // Proves: server.address is 127.0.0.1 (no external exposure of the admin and lab surface).
        assertEquals("127.0.0.1", serverAddress);
        assertEquals("127.0.0.1", context.getEnvironment().getProperty("server.address"));
    }

    @Test
    void errorBodiesNeverContainDatabaseOrJavaInternals() {
        // Proves: clients never see SQL text, driver names, exception class names or stack traces on forced error paths.
        List<Response> errors = List.of(
                http.get("/accounts/ACC-ZZZ"),
                http.get("/accounts/ACC_A"),
                http.get("/accounts/" + A + "/ledger?limit=abc"),
                http.get("/no/such/path"),
                http.post("/transfers", "{\"from\":", Map.of("Idempotency-Key", newKey())),
                transfer(newKey(), A, B, OPENING + 1),
                transfer(newKey(), A, "ACC-ZZZ", STANDARD),
                http.post("/transfers", transferBody(A, B, STANDARD, null), Map.of()));
        for (Response response : errors) {
            assertTrue(response.status() >= 400 && response.status() < 500, "a client error: " + response.status() + " " + response.body());
            for (String forbidden : List.of("org.postgresql", "SQL", "Exception", "java.lang", "\"trace\"", "stackTrace", "\tat ", "at com.")) {
                assertFalse(response.bodyContains(forbidden), "error body leaks '" + forbidden + "': " + response.body());
            }
        }
    }

    @Test
    void actuatorExposesOnlyHealthAndMetrics() {
        // Proves: health and metrics are served; env, beans, heapdump and the other sensitive endpoints are 404.
        assertEquals(200, http.get("/actuator/health").status());
        assertEquals(200, http.get("/actuator/metrics").status());
        for (String endpoint : List.of("env", "beans", "heapdump", "threaddump", "mappings", "configprops", "loggers", "shutdown")) {
            Response response = http.get("/actuator/" + endpoint);
            assertEquals(404, response.status(), endpoint + " -> " + response.body());
        }
    }
}
`````

## `src/test/java/com/senior/pocketbank/TransferContractTest.java`

`````java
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
`````

## `src/test/java/com/senior/pocketbank/UnsafeAndIsolationTest.java`

`````java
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
`````

## `src/test/java/com/senior/pocketbank/engine/jdbc/SqlStatesTest.java`

`````java
package com.senior.pocketbank.engine.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DeadlockLoserDataAccessException;

import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.RetryableTransferException.Kind;

/**
 * Pure unit tests (no database) of the SQLSTATE classification: the state is found directly on the exception or anywhere in
 * its cause chain (Spring and Hibernate wrap the driver exception). The test is in the same package as {@link SqlStates}
 * so it works whether the helpers are public or package-private.
 *
 * <p>Assumption (reported): the constraint fragment of {@code isUniqueViolation} is matched against the exception message
 * (the PostgreSQL message names the violated constraint).
 */
class SqlStatesTest {

    private static final String UNIQUE_MESSAGE =
            "ERROR: duplicate key value violates unique constraint \"transfers_idempotency_key_key\"";

    private static SQLException sql(String state) {
        return new SQLException("test failure", state);
    }

    @Test
    void serializationFailure40001IsClassifiedAsSerialization() {
        // Proves: 40001 maps to the SERIALIZATION retry kind.
        assertEquals(Optional.of(Kind.SERIALIZATION), SqlStates.classify(sql("40001")));
    }

    @Test
    void deadlock40P01IsClassifiedAsDeadlock() {
        // Proves: 40P01 maps to the DEADLOCK retry kind.
        assertEquals(Optional.of(Kind.DEADLOCK), SqlStates.classify(sql("40P01")));
    }

    @Test
    void lockTimeout55P03IsClassifiedAsLockTimeout() {
        // Proves: 55P03 maps to the LOCK_TIMEOUT retry kind.
        assertEquals(Optional.of(Kind.LOCK_TIMEOUT), SqlStates.classify(sql("55P03")));
    }

    @Test
    void theStateIsFoundWhenTheSqlExceptionIsNestedInACause() {
        // Proves: wrapped exceptions (runtime wrapper, then Spring's translation) are unwrapped through the cause chain.
        assertEquals(Optional.of(Kind.SERIALIZATION),
                SqlStates.classify(new RuntimeException("wrapper", sql("40001"))));
        assertEquals(Optional.of(Kind.DEADLOCK),
                SqlStates.classify(new DeadlockLoserDataAccessException("translated", sql("40P01"))));
        assertEquals(Optional.of(Kind.LOCK_TIMEOUT),
                SqlStates.classify(new IllegalStateException("outer", new RuntimeException("middle", sql("55P03")))));
    }

    @Test
    void theStateIsFoundSeveralCausesDeep() {
        // Proves: depth does not matter: four wrappers around the driver exception.
        Throwable deep = new RuntimeException("a", new RuntimeException("b", new RuntimeException("c",
                new RuntimeException("d", sql("40P01")))));
        assertEquals(Optional.of(Kind.DEADLOCK), SqlStates.classify(deep));
    }

    @Test
    void anUnknownSqlStateIsNotClassified() {
        // Proves: unique violation, check violation and other states are NOT retryable.
        for (String state : new String[] {"23505", "23514", "23503", "42P01", "57014", "08006", "XX000"}) {
            assertEquals(Optional.empty(), SqlStates.classify(sql(state)), "state " + state + " is not retryable");
        }
    }

    @Test
    void anExceptionWithoutSqlStateOrCauseIsNotClassified() {
        // Proves: a null SQLSTATE and a plain exception give an empty result instead of an error.
        assertEquals(Optional.empty(), SqlStates.classify(new SQLException("no state")));
        assertEquals(Optional.empty(), SqlStates.classify(new RuntimeException("plain")));
        assertEquals(Optional.empty(), SqlStates.classify(new RuntimeException("wrapper", new IllegalStateException("inner"))));
    }

    @Test
    void aRetryableTransferExceptionKindEnumHasTheFiveDocumentedValues() {
        // Proves: the Kind values the classifier returns are part of the domain contract (brief section 2).
        assertEquals(5, RetryableTransferException.Kind.values().length);
        assertEquals(Kind.SERIALIZATION, Kind.valueOf("SERIALIZATION"));
        assertEquals(Kind.DEADLOCK, Kind.valueOf("DEADLOCK"));
        assertEquals(Kind.LOCK_TIMEOUT, Kind.valueOf("LOCK_TIMEOUT"));
    }

    @Test
    void statementCancellation57014IsRecognisedDirectlyAndNested() {
        // Proves: isCancelled finds 57014 (statement timeout / cancel) on the exception and in its causes.
        assertTrue(SqlStates.isCancelled(sql("57014")), "direct");
        assertTrue(SqlStates.isCancelled(new RuntimeException("wrapper", sql("57014"))), "nested");
    }

    @Test
    void otherStatesAndPlainExceptionsAreNotCancellations() {
        // Proves: isCancelled is false for the retryable states, unrelated states and exceptions without a state.
        assertFalse(SqlStates.isCancelled(sql("40001")));
        assertFalse(SqlStates.isCancelled(sql("40P01")));
        assertFalse(SqlStates.isCancelled(sql("55P03")));
        assertFalse(SqlStates.isCancelled(sql("23505")));
        assertFalse(SqlStates.isCancelled(new RuntimeException("plain")));
    }

    @Test
    void uniqueViolationWithAMatchingConstraintFragmentIsRecognised() {
        // Proves: 23505 whose message names the idempotency constraint is the idempotency race.
        SQLException e = new SQLException(UNIQUE_MESSAGE, "23505");
        assertTrue(SqlStates.isUniqueViolation(e, "idempotency_key"), "direct");
        assertTrue(SqlStates.isUniqueViolation(new RuntimeException("wrapper", e), "idempotency_key"), "nested");
    }

    @Test
    void uniqueViolationWithoutAFragmentMatchesAnyUniqueViolation() {
        // Proves: an empty fragment means "any unique violation"; other states never match.
        assertTrue(SqlStates.isUniqueViolation(new SQLException(UNIQUE_MESSAGE, "23505"), ""), "any 23505");
        assertFalse(SqlStates.isUniqueViolation(new SQLException("check failed", "23514"), ""), "23514 is not unique");
        assertFalse(SqlStates.isUniqueViolation(new RuntimeException("plain"), ""), "plain exception");
    }

    @Test
    void uniqueViolationOfAnotherConstraintIsNotTheIdempotencyRace() {
        // Proves: a fragment that the message does not contain is rejected, so other unique violations are not swallowed as replays.
        SQLException other = new SQLException(
                "ERROR: duplicate key value violates unique constraint \"ledger_entries_transfer_id_direction_key\"", "23505");
        assertFalse(SqlStates.isUniqueViolation(other, "idempotency_key"));
    }

    @Test
    void aMatchingFragmentWithAnotherSqlStateIsNotAUniqueViolation() {
        // Proves: the state is checked, not only the text: a 40001 whose message mentions the constraint does not match.
        SQLException e = new SQLException(UNIQUE_MESSAGE, "40001");
        assertFalse(SqlStates.isUniqueViolation(e, "idempotency_key"));
    }
}
`````

## `src/test/java/com/senior/pocketbank/service/RetryPolicyTest.java`

`````java
package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pure unit tests (no Spring, no database) of the full-jitter backoff arithmetic: ceiling =
 * {@code min(max, base * 2^(attempt-1))}, jitter = a value in {@code [0, ceiling]}. The test is in the same package as
 * {@link RetryPolicy} so it works whether the helpers are public or package-private.
 */
class RetryPolicyTest {

    private static final long BASE = 10;
    private static final long MAX = 200;

    @Test
    void attemptOneCeilingEqualsTheBaseBackoff() {
        // Proves: the first retry waits at most the base value.
        assertEquals(10L, RetryPolicy.backoffCeilingMs(1, BASE, MAX), "attempt 1 ceiling is the base");
        assertEquals(1L, RetryPolicy.backoffCeilingMs(1, 1, MAX), "attempt 1 ceiling is the base for base 1");
    }

    @Test
    void theCeilingDoublesWithEveryAttempt() {
        // Proves: exponential growth: 10, 20, 40, 80, 160 for attempts 1..5.
        long[] expected = {10, 20, 40, 80, 160};
        for (int attempt = 1; attempt <= expected.length; attempt++) {
            assertEquals(expected[attempt - 1], RetryPolicy.backoffCeilingMs(attempt, BASE, MAX), "attempt " + attempt);
        }
    }

    @Test
    void theCeilingIsCappedAtTheMaximum() {
        // Proves: attempt 6 would be 320 ms but the cap is 200 ms; later attempts stay at the cap.
        assertEquals(MAX, RetryPolicy.backoffCeilingMs(6, BASE, MAX), "attempt 6 is capped");
        assertEquals(MAX, RetryPolicy.backoffCeilingMs(7, BASE, MAX), "attempt 7 is capped");
        assertEquals(MAX, RetryPolicy.backoffCeilingMs(20, BASE, MAX), "attempt 20 is capped");
    }

    @Test
    void aHugeAttemptNumberDoesNotOverflow() {
        // Proves: 2^(attempt-1) overflows long for attempt >= 64: the result must still be the cap, never negative or zero.
        for (int attempt : new int[] {31, 32, 33, 62, 63, 64, 65, 100, 1_000, Integer.MAX_VALUE}) {
            long ceiling = RetryPolicy.backoffCeilingMs(attempt, BASE, MAX);
            assertEquals(MAX, ceiling, "attempt " + attempt + " must be the cap, not an overflowed value");
        }
    }

    @Test
    void aHugeBaseDoesNotOverflowEither() {
        // Proves: base * 2^n overflowing long still yields the cap.
        assertEquals(1_000L, RetryPolicy.backoffCeilingMs(5, Long.MAX_VALUE / 2, 1_000), "huge base, small attempt");
        assertEquals(1_000L, RetryPolicy.backoffCeilingMs(60, Long.MAX_VALUE / 2, 1_000), "huge base, large attempt");
    }

    @Test
    void aBaseAboveTheMaximumIsCappedAtTheMaximum() {
        // Proves: the cap also applies to the very first attempt.
        assertEquals(200L, RetryPolicy.backoffCeilingMs(1, 500, 200), "base 500 is capped to 200");
    }

    @Test
    void theCeilingIsNeverNegativeAndNeverDecreasesAcrossAttempts() {
        // Proves: monotonic and bounded for attempts 1..200: 0 <= ceiling <= max, non-decreasing.
        long previous = 0;
        for (int attempt = 1; attempt <= 200; attempt++) {
            long ceiling = RetryPolicy.backoffCeilingMs(attempt, BASE, MAX);
            assertTrue(ceiling >= 0, "attempt " + attempt + " ceiling is not negative: " + ceiling);
            assertTrue(ceiling <= MAX, "attempt " + attempt + " ceiling is within the cap: " + ceiling);
            assertTrue(ceiling >= previous, "attempt " + attempt + " ceiling does not decrease: " + ceiling + " < " + previous);
            previous = ceiling;
        }
    }

    @Test
    void jitterStaysBetweenZeroAndTheCeiling() {
        // Proves: full jitter: every sample is within [0, ceiling] (inclusive).
        for (long ceiling : new long[] {1, 10, 50, 200}) {
            for (int i = 0; i < 5_000; i++) {
                long jitter = RetryPolicy.jitterMs(ceiling);
                assertTrue(jitter >= 0 && jitter <= ceiling, "jitter " + jitter + " must be within [0, " + ceiling + "]");
            }
        }
    }

    @Test
    void jitterOfAZeroCeilingIsZero() {
        // Proves: no wait is possible when the ceiling is zero.
        for (int i = 0; i < 100; i++) {
            assertEquals(0L, RetryPolicy.jitterMs(0), "jitter of ceiling 0");
        }
    }

    @Test
    void jitterCoversBothHalvesOfTheRange() {
        // Proves: the jitter is really random over the range (not a constant): low and high samples both occur.
        long min = Long.MAX_VALUE;
        long max = Long.MIN_VALUE;
        for (int i = 0; i < 5_000; i++) {
            long jitter = RetryPolicy.jitterMs(100);
            min = Math.min(min, jitter);
            max = Math.max(max, jitter);
        }
        assertTrue(min < 30, "some sample is in the lower part of [0, 100]: min " + min);
        assertTrue(max > 70, "some sample is in the upper part of [0, 100]: max " + max);
    }
}
`````

## `src/test/java/com/senior/pocketbank/support/AbstractPocketBankTest.java`

`````java
package com.senior.pocketbank.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.senior.pocketbank.port.FixtureEngine;
import com.senior.pocketbank.support.HttpSupport.Response;

/**
 * Common base of every Spring test of this project.
 *
 * <p>One real PostgreSQL, one schema ({@code pocketbank_test}): all test classes share the same tables, so they MUST run
 * sequentially (the Surefire default; do not enable JUnit or Surefire parallel execution). Each test starts from a known
 * state: {@code POST /admin/fixture/reset} (ACC-A and ACC-B with 1,000,000 minor units each, ledger and transfers emptied)
 * and {@code POST /admin/stats/reset}.
 *
 * <p>The admin token is NEVER a literal: it is generated at JVM start ({@link #TOKEN}), published to the Spring environment
 * as {@code pocketbank.test.admin-token} through {@code @DynamicPropertySource}, and the contexts map it with the constant
 * {@link #ADMIN_TOKEN_PROPERTY} (a placeholder). A class that wants a different token (for example an empty one) declares its
 * own {@code @SpringBootTest} with a literal {@code pocketbank.admin.token=} instead of that constant.
 *
 * <p>The {@code @SpringBootTest} here (lab mode on, persistence {@code jdbc}) is the shared default: subclasses that do not
 * declare their own annotation reuse ONE cached application context and therefore ONE connection pool. Classes that need
 * different properties declare their own annotation and are marked {@code @DirtiesContext(AFTER_CLASS)} so their pool is
 * closed afterwards and the database never sees more than two pools at once.
 *
 * <p>The database is checked before any context starts: an unreachable database or a missing password fails the class with
 * a clear message (never a skip). Spring Boot 4 has no TestRestTemplate in these tests: they use {@link HttpSupport}.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPocketBankTest.ADMIN_TOKEN_PROPERTY,
            AbstractPocketBankTest.LAB_ENABLED,
            "pocketbank.persistence=jdbc"
        })
public abstract class AbstractPocketBankTest {

    /** Maps the application's admin token to the per-run random token (placeholder resolved by the environment). */
    public static final String ADMIN_TOKEN_PROPERTY = "pocketbank.admin.token=${pocketbank.test.admin-token}";
    /** Lab endpoints on. */
    public static final String LAB_ENABLED = "pocketbank.lab.enabled=true";

    /** Random per JVM run, never a secret of the project and never written anywhere. */
    protected static final String TOKEN = "pbt-" + UUID.randomUUID().toString().replace("-", "");

    protected static final String A = "ACC-A";
    protected static final String B = "ACC-B";
    protected static final long OPENING = 1_000_000L;
    protected static final long STANDARD = 50_000L;

    @Value("${local.server.port}")
    protected int port;

    @Autowired(required = false)
    protected FixtureEngine fixtureEngine;

    protected HttpSupport http;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        DbTestSupport.springProperties().forEach((key, value) -> registry.add(key, () -> value));
        registry.add("pocketbank.test.admin-token", () -> TOKEN);
    }

    @BeforeAll
    protected static void requireDatabase() {
        DbTestSupport.requireDatabase();
    }

    @BeforeEach
    protected void resetSharedState() {
        http = new HttpSupport(port);
        if (adminTokenConfigured()) {
            Response reset = resetFixture(2, OPENING);
            assertEquals(200, reset.status(), "the fixture reset before each test must work: " + reset.body());
            Response stats = http.post("/admin/stats/reset", null, adminHeaders());
            assertEquals(200, stats.status(), "the stats reset before each test must work: " + stats.body());
        } else {
            assertNotNull(fixtureEngine, "a context without admin token needs the FixtureEngine bean to reset the fixture");
            fixtureEngine.reset(OPENING, 2);
        }
    }

    /** False in a context whose admin token is empty (then the fixture is reset through the FixtureEngine bean). */
    protected boolean adminTokenConfigured() {
        return true;
    }

    // ------------------------------------------------------------------ request helpers

    protected static Map<String, String> adminHeaders() {
        return Map.of("X-Admin-Token", TOKEN);
    }

    /** A fresh valid idempotency key (40 characters). */
    protected static String newKey() {
        return "key-" + UUID.randomUUID();
    }

    /** The JSON body of a transfer; {@code extraFields} (already JSON, without braces) is appended when not blank. */
    protected static String transferBody(String from, String to, long amount, String extraFields) {
        String tail = extraFields == null || extraFields.isBlank() ? "" : "," + extraFields;
        return "{\"from\":\"" + from + "\",\"to\":\"" + to + "\",\"amountMinor\":" + amount + tail + "}";
    }

    /** Lab option fields as JSON text; null arguments are left out. */
    protected static String labOptions(String strategy, String isolation, String lockOrder, Integer gapMs, String failAt) {
        List<String> parts = new ArrayList<>();
        if (strategy != null) {
            parts.add("\"strategy\":\"" + strategy + "\"");
        }
        if (isolation != null) {
            parts.add("\"isolation\":\"" + isolation + "\"");
        }
        if (lockOrder != null) {
            parts.add("\"lockOrder\":\"" + lockOrder + "\"");
        }
        if (gapMs != null) {
            parts.add("\"gapMs\":" + gapMs);
        }
        if (failAt != null) {
            parts.add("\"failAt\":\"" + failAt + "\"");
        }
        return String.join(",", parts);
    }

    /** POST /transfers with the given key. */
    protected Response transfer(String key, String from, String to, long amount) {
        return http.post("/transfers", transferBody(from, to, amount, null), Map.of("Idempotency-Key", key));
    }

    /** POST /lab/transfers with the given key and option fields. */
    protected Response labTransfer(String key, String from, String to, long amount, String extraFields) {
        return http.post("/lab/transfers", transferBody(from, to, amount, extraFields), Map.of("Idempotency-Key", key));
    }

    protected Response resetFixture(int accounts, long balanceMinor) {
        return http.post("/admin/fixture/reset?balanceMinor=" + balanceMinor + "&accounts=" + accounts
                + "&confirm=RESET-POCKETBANK", null, adminHeaders());
    }

    protected Response account(String id) {
        Response response = http.get("/accounts/" + id);
        assertEquals(200, response.status(), "GET /accounts/" + id + " -> " + response.body());
        return response;
    }

    protected long balance(String id) {
        return JsonText.longField(account(id).body(), "balanceMinor");
    }

    protected Response reconciliation() {
        Response response = http.get("/audit/reconciliation");
        assertEquals(200, response.status(), "GET /audit/reconciliation -> " + response.body());
        return response;
    }

    /** The reconciliation object of one account id, from the {@code accounts} array. */
    protected static String accountRecon(String reconciliationBody, String id) {
        for (String object : JsonText.arrayObjects(reconciliationBody, "accounts")) {
            if (id.equals(JsonText.stringField(object, "id"))) {
                return object;
            }
        }
        throw new AssertionError("account " + id + " is not in the reconciliation: " + reconciliationBody);
    }

    /** Asserts INV-TOTAL, INV-LEDGER, INV-PAIRED and the sum of balances through the reconciliation endpoint. */
    protected void assertReconciled(String when, long expectedTotalMinor) {
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertTrue(JsonText.boolField(top, "ok"), "reconciliation must be ok (INV-LEDGER, INV-TOTAL, INV-PAIRED) " + when
                + ": " + body);
        assertTrue(JsonText.boolField(top, "totalOk"), "INV-TOTAL must hold " + when + ": " + body);
        assertEquals(expectedTotalMinor, JsonText.longField(top, "totalBalanceMinor"),
                "INV-TOTAL: the sum of all balances must be unchanged " + when);
        assertEquals(0L, JsonText.longField(top, "unpairedTransfers"), "INV-PAIRED: no unpaired transfer " + when);
        for (String object : JsonText.arrayObjects(body, "accounts")) {
            assertTrue(JsonText.boolField(object, "ok"), "INV-LEDGER per account must hold " + when + ": " + object);
            assertTrue(JsonText.longField(object, "balanceMinor") >= 0, "INV-NONNEG: no negative balance " + when);
        }
    }

    /** Number of ledger entries in the whole system, from the reconciliation. */
    protected long ledgerEntryCount() {
        return JsonText.longField(JsonText.withoutArray(reconciliation().body(), "accounts"), "ledgerEntries");
    }

    /** Asserts that the standard two-account fixture is untouched: opening balances, empty ledger, ok reconciliation. */
    protected void assertNothingWritten(String when) {
        assertEquals(OPENING, balance(A), "ACC-A balance must be unchanged " + when);
        assertEquals(OPENING, balance(B), "ACC-B balance must be unchanged " + when);
        assertEquals(0L, ledgerEntryCount(), "no ledger entry may exist " + when);
        assertEquals("[]", http.get("/accounts/" + A + "/ledger").body().trim(), "ACC-A ledger must be empty " + when);
        assertEquals("[]", http.get("/accounts/" + B + "/ledger").body().trim(), "ACC-B ledger must be empty " + when);
        assertReconciled(when, 2 * OPENING);
    }

    protected Response stats() {
        Response response = http.get("/admin/stats", adminHeaders());
        assertEquals(200, response.status(), "GET /admin/stats -> " + response.body());
        return response;
    }

    /** One counter of the {@code transfers} section of GET /admin/stats. */
    protected int counter(String name) {
        return JsonText.intFieldInSection(stats().body(), "transfers", name);
    }

    /** Polls until the connection pool reports no active connection (all transactions have finished). */
    protected void awaitPoolIdle() {
        Waits.until(Duration.ofSeconds(10),
                () -> JsonText.intFieldInSection(stats().body(), "pool", "active") == 0,
                () -> "the pool still has active connections: " + stats().body());
    }

    /** Runs the same request together on {@code count} threads, alternating A to B and B to A; fresh key per request. */
    protected List<Response> mixedTransfersTogether(int count, long amount, String labFields) {
        List<Callable<Response>> tasks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            boolean forward = i % 2 == 0;
            String from = forward ? A : B;
            String to = forward ? B : A;
            String key = newKey();
            tasks.add(() -> labFields == null
                    ? transfer(key, from, to, amount)
                    : labTransfer(key, from, to, amount, labFields));
        }
        return Concurrent.valuesTogether(tasks);
    }

    /** Number of responses with the given status. */
    protected static int countStatus(List<Response> responses, int status) {
        int count = 0;
        for (Response response : responses) {
            if (response.status() == status) {
                count++;
            }
        }
        return count;
    }

    /** Asserts a standard error body: the three fields and the matching status number. */
    protected static void assertErrorShape(Response response, int status, String code) {
        assertEquals(status, response.status(), "HTTP status: " + response.body());
        assertTrue(response.bodyContains("\"status\":" + status), "body status field must equal " + status + ": " + response.body());
        assertTrue(response.bodyContains("\"error\":\"" + code + "\""), "error code must be " + code + ": " + response.body());
        assertTrue(response.bodyContains("\"message\":\""), "body must carry a message field: " + response.body());
        assertFalse(response.body().isBlank(), "error body must not be empty");
    }
}
`````

## `src/test/java/com/senior/pocketbank/support/Concurrent.java`

`````java
package com.senior.pocketbank.support;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Runs tasks on separate threads and releases them at the same moment through a latch (a deterministic start barrier, no
 * sleeps). Every task gets its own thread, so none of them waits for a pool slot.
 */
public final class Concurrent {

    private static final long LIMIT_SECONDS = 90;

    /** Result or failure of one task. */
    public record Outcome<T>(T value, Throwable error) {

        public boolean ok() {
            return error == null;
        }
    }

    private Concurrent() {
    }

    /** Starts all tasks, waits until every thread is ready, releases them together and returns the outcomes in task order. */
    public static <T> List<Outcome<T>> runTogether(List<Callable<T>> tasks) {
        int count = tasks.size();
        ExecutorService pool = Executors.newFixedThreadPool(count, runnable -> {
            Thread thread = new Thread(runnable, "concurrent-task");
            thread.setDaemon(true);
            return thread;
        });
        try {
            CountDownLatch ready = new CountDownLatch(count);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Outcome<T>>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(pool.submit((Callable<Outcome<T>>) () -> {
                    ready.countDown();
                    go.await();
                    try {
                        return new Outcome<>(task.call(), null);
                    } catch (Throwable t) {
                        return new Outcome<>(null, t);
                    }
                }));
            }
            if (!ready.await(LIMIT_SECONDS, TimeUnit.SECONDS)) {
                throw new AssertionError("not all " + count + " task threads started within " + LIMIT_SECONDS + " s");
            }
            go.countDown();
            List<Outcome<T>> outcomes = new ArrayList<>();
            for (Future<Outcome<T>> future : futures) {
                outcomes.add(future.get(LIMIT_SECONDS, TimeUnit.SECONDS));
            }
            return outcomes;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting for concurrent tasks", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new AssertionError("concurrent tasks did not finish: " + e, e);
        } finally {
            pool.shutdownNow();
        }
    }

    /** Like {@link #runTogether} but returns the values and fails the test when any task threw. */
    public static <T> List<T> valuesTogether(List<Callable<T>> tasks) {
        List<T> values = new ArrayList<>();
        for (Outcome<T> outcome : runTogether(tasks)) {
            if (!outcome.ok()) {
                throw new AssertionError("a concurrent task failed: " + outcome.error(), outcome.error());
            }
            values.add(outcome.value());
        }
        return values;
    }
}
`````

## `src/test/java/com/senior/pocketbank/support/DbTestSupport.java`

`````java
package com.senior.pocketbank.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Where the tests find their REAL PostgreSQL (never H2). Settings come only from the environment:
 * {@code POCKETBANK_TEST_JDBC_URL} (optional, defaults to the Compose database with schema {@code pocketbank_test}) and
 * {@code PB_DB_PASSWORD} (required, never has a default and is never printed). A missing password or an unreachable
 * database throws an {@link AssertionError} so the tests FAIL loudly instead of being skipped.
 */
public final class DbTestSupport {

    public static final String URL_ENV = "POCKETBANK_TEST_JDBC_URL";
    public static final String PASSWORD_ENV = "PB_DB_PASSWORD";
    public static final String DEFAULT_URL =
            "jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test";
    public static final String USERNAME = "pocketbank_app";

    private static final String HINT =
            "Run the tests with `bash scripts/test.sh` from the week-03 folder: it starts the Compose PostgreSQL database"
                    + " and passes the URL and the generated application password through the environment.";

    private static boolean verified;

    private DbTestSupport() {
    }

    /** The JDBC URL from the environment, or the documented default. */
    public static String jdbcUrl() {
        String value = System.getenv(URL_ENV);
        String url = value == null || value.isBlank() ? DEFAULT_URL : value.trim();
        if (!url.startsWith("jdbc:postgresql:")) {
            throw new AssertionError(URL_ENV + " must be a jdbc:postgresql: URL (these tests never use H2 or any other"
                    + " in-memory database). " + HINT);
        }
        return url;
    }

    /** The application password from the environment; fails with a clear message when it is absent. */
    public static String password() {
        String value = System.getenv(PASSWORD_ENV);
        if (value == null || value.isBlank()) {
            throw new AssertionError("The environment variable " + PASSWORD_ENV + " is not set, so the tests cannot log in"
                    + " to the test database. " + HINT);
        }
        return value;
    }

    /**
     * Opens one connection (5 second limit) and closes it again. Throws {@link AssertionError} when the password is missing
     * or the database cannot be reached. A success is remembered for the rest of the JVM run.
     */
    public static synchronized void requireDatabase() {
        if (verified) {
            return;
        }
        String url = jdbcUrl();
        try (Connection connection = DriverManager.getConnection(url, properties())) {
            if (!connection.isValid(5)) {
                throw new AssertionError("The test database at " + describe(url) + " answered but the connection is not"
                        + " valid. " + HINT);
            }
        } catch (SQLException e) {
            throw new AssertionError("The test database at " + describe(url) + " is not reachable or refused the login ("
                    + e.getClass().getSimpleName() + "). The tests need a real PostgreSQL and do NOT skip without one. "
                    + HINT, e);
        }
        verified = true;
    }

    /** A new auto-commit connection to the test schema as the application role; the caller closes it. */
    public static Connection connect() throws SQLException {
        requireDatabase();
        return DriverManager.getConnection(jdbcUrl(), properties());
    }

    /** The properties for {@code @DynamicPropertySource}: datasource URL, user and password. Verifies the database first. */
    public static Map<String, String> springProperties() {
        requireDatabase();
        Map<String, String> properties = new LinkedHashMap<>();
        properties.put("spring.datasource.url", jdbcUrl());
        properties.put("spring.datasource.username", USERNAME);
        properties.put("spring.datasource.password", password());
        return properties;
    }

    private static Properties properties() {
        Properties properties = new Properties();
        properties.setProperty("user", USERNAME);
        properties.setProperty("password", password());
        properties.setProperty("loginTimeout", "5");
        properties.setProperty("connectTimeout", "5");
        return properties;
    }

    /** The URL without its query part, so a message can never carry a password given as a URL parameter. */
    private static String describe(String url) {
        int query = url.indexOf('?');
        return query < 0 ? url : url.substring(0, query);
    }
}
`````

## `src/test/java/com/senior/pocketbank/support/HttpSupport.java`

`````java
package com.senior.pocketbank.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimal blocking HTTP client for the tests (java.net.http, HTTP/1.1, loopback only, every call has a timeout). The
 * checked exceptions of {@link HttpClient} are converted to unchecked ones so helpers can be used inside lambdas.
 */
public final class HttpSupport {

    /** Status, body and headers of one response. */
    public record Response(int status, String body, Map<String, List<String>> headers) {

        /** First value of a header (case-insensitive name) or null. */
        public String header(String name) {
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
                    return entry.getValue().get(0);
                }
            }
            return null;
        }

        public boolean bodyContains(String fragment) {
            return body.contains(fragment);
        }
    }

    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String base;
    private final Duration timeout;

    public HttpSupport(int port) {
        this(port, DEFAULT_TIMEOUT);
    }

    public HttpSupport(int port, Duration timeout) {
        this.base = "http://127.0.0.1:" + port;
        this.timeout = timeout;
    }

    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    public Response get(String path, Map<String, String> headers) {
        return send("GET", path, null, headers);
    }

    public Response post(String path, String jsonBody, Map<String, String> headers) {
        return send("POST", path, jsonBody, headers);
    }

    public Response delete(String path) {
        return send("DELETE", path, null, Map.of());
    }

    /**
     * Sends any method; a non-null body is sent as {@code application/json} unless the caller passes its own
     * {@code Content-Type} (caller headers replace the default).
     */
    public Response send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(timeout);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
            builder.setHeader("Content-Type", "application/json");
        }
        headers.forEach(builder::setHeader);
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body(), response.headers().map());
        } catch (IOException e) {
            throw new UncheckedIOException(method + " " + path + " failed: " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(method + " " + path + " was interrupted", e);
        }
    }
}
`````

## `src/test/java/com/senior/pocketbank/support/JsonText.java`

`````java
package com.senior.pocketbank.support;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tiny readers for the flat JSON the API returns (no JSON library is used in these tests). Objects are assumed to be flat
 * (no nested braces inside array elements) and string values to contain no braces or brackets, which holds for every
 * PocketBank response.
 */
public final class JsonText {

    private JsonText() {
    }

    /** The first {@code "field":<integer>} in the text. */
    public static int intField(String json, String field) {
        return (int) longField(json, field);
    }

    /** The first {@code "field":<integer>} in the text, as a long (money is a long of minor units). */
    public static long longField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":(-?\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no integer field \"" + field + "\" in: " + json);
        }
        return Long.parseLong(matcher.group(1));
    }

    /** The first {@code "field":true|false} in the text. */
    public static boolean boolField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":(true|false)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no boolean field \"" + field + "\" in: " + json);
        }
        return Boolean.parseBoolean(matcher.group(1));
    }

    /** The first {@code "field":"<string>"} in the text. */
    public static String stringField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":\"([^\"]*)\"").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no string field \"" + field + "\" in: " + json);
        }
        return matcher.group(1);
    }

    /** The first integer {@code field} inside {@code "section":{...}} (the section object must not nest further). */
    public static int intFieldInSection(String json, String section, String field) {
        Matcher matcher = Pattern.compile(
                "\"" + Pattern.quote(section) + "\":\\{[^}]*?\"" + Pattern.quote(field) + "\":(-?\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no integer field \"" + field + "\" in section \"" + section + "\" of: " + json);
        }
        return Integer.parseInt(matcher.group(1));
    }

    /** The text without {@code "name":[ ... ]} so top-level fields can be read without array elements shadowing them. */
    public static String withoutArray(String json, String name) {
        int start = json.indexOf("\"" + name + "\":[");
        if (start < 0) {
            throw new AssertionError("no array \"" + name + "\" in: " + json);
        }
        int end = json.indexOf(']', start);
        if (end < 0) {
            throw new AssertionError("array \"" + name + "\" is not closed in: " + json);
        }
        return json.substring(0, start) + json.substring(end + 1);
    }

    /**
     * The flat objects of an array: the array named {@code arrayName}, or the top-level array when {@code arrayName} is
     * null.
     */
    public static List<String> arrayObjects(String json, String arrayName) {
        int start;
        if (arrayName == null) {
            start = json.indexOf('[');
        } else {
            int named = json.indexOf("\"" + arrayName + "\":[");
            start = named < 0 ? -1 : json.indexOf('[', named);
        }
        if (start < 0) {
            throw new AssertionError("no array " + (arrayName == null ? "" : "\"" + arrayName + "\" ") + "in: " + json);
        }
        List<String> objects = new ArrayList<>();
        int depth = 0;
        int objectStart = -1;
        for (int i = start + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') {
                if (depth == 0) {
                    objectStart = i;
                }
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    objects.add(json.substring(objectStart, i + 1));
                }
            } else if (c == ']' && depth == 0) {
                break;
            }
        }
        return objects;
    }
}
`````

## `src/test/java/com/senior/pocketbank/support/Waits.java`

`````java
package com.senior.pocketbank.support;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Bounded waiting helpers. Nothing here waits forever; every wait fails the test with a message when it runs out. */
public final class Waits {

    private static final long POLL_MS = 20;

    private Waits() {
    }

    /** Polls {@code condition} every 20 ms until it is true, failing with {@code failure} after {@code limit}. */
    public static void until(Duration limit, BooleanSupplier condition, Supplier<String> failure) {
        long deadline = System.nanoTime() + limit.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() >= deadline) {
                throw new AssertionError("condition not reached within " + limit.toMillis() + " ms: " + failure.get());
            }
            try {
                Thread.sleep(POLL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while polling", e);
            }
        }
    }

    /** Waits on a latch for at most 15 seconds; an unchecked failure when it is not opened in time or on interrupt. */
    public static void await(CountDownLatch latch) {
        try {
            if (!latch.await(15, TimeUnit.SECONDS)) {
                throw new IllegalStateException("latch not released within 15 s");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting on a latch", e);
        }
    }
}
`````

