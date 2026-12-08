package com.senior.parcelpath.mvc.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** Assertions shared by the test classes. */
public final class Asserts {

    /** Text fragments that must never appear in an error body (class names, stack traces, SQL). */
    public static final List<String> INTERNALS = List.of("org.", "java.", "Exception", "\tat ", "SQL", "stackTrace");

    private Asserts() {
    }

    /**
     * Asserts the uniform error body of brief 3.1: HTTP status, JSON properties {@code status}, {@code error} and
     * {@code message} in this order, a request id header and no internals.
     */
    public static void error(Response response, int status, String code) {
        assertEquals(status, response.status(), "HTTP status, body: " + response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals(status, Json.num(body, "status"), "body.status: " + response.body());
        assertEquals(code, Json.str(body, "error"), "body.error: " + response.body());
        String message = Json.str(body, "message");
        assertNotNull(message, "body.message missing: " + response.body());
        assertFalse(message.isBlank(), "body.message must not be blank: " + response.body());
        assertTrue(response.body().startsWith("{\"status\":" + status + ",\"error\":\"" + code + "\",\"message\":\""),
                "property order of the error body: " + response.body());
        assertNotNull(response.header("X-Request-Id"), "every response carries X-Request-Id");
        noInternals(response);
    }

    /** Asserts that none of {@link #INTERNALS} occurs in the body. */
    public static void noInternals(Response response) {
        for (String forbidden : INTERNALS) {
            assertFalse(response.body().contains(forbidden), "body leaks '" + forbidden + "': " + response.body());
        }
    }
}
