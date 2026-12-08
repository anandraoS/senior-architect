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
