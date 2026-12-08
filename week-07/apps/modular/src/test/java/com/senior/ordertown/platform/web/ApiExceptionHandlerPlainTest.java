package com.senior.ordertown.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.web.ApiJson;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context, no Spring import here) of the pure mapping methods of {@link ApiExceptionHandler} and of
 * the two handler methods that build the contract body. GENERATED / NOT EXECUTED.
 */
class ApiExceptionHandlerPlainTest {

    private static List<String> names(JsonNode node) {
        List<String> names = new ArrayList<>();
        for (String name : node.propertyNames()) {
            names.add(name);
        }
        return names;
    }

    @Test
    void everyErrorKindMapsToItsOwnStatus() {
        assertEquals(400, ApiExceptionHandler.statusFor(ErrorKind.INVALID));
        assertEquals(404, ApiExceptionHandler.statusFor(ErrorKind.NOT_FOUND));
        assertEquals(409, ApiExceptionHandler.statusFor(ErrorKind.CONFLICT));
        assertEquals(422, ApiExceptionHandler.statusFor(ErrorKind.UNPROCESSABLE));
        Set<Integer> distinct = new HashSet<>();
        for (ErrorKind kind : ErrorKind.values()) {
            distinct.add(ApiExceptionHandler.statusFor(kind));
        }
        assertEquals(ErrorKind.values().length, distinct.size());
    }

    @Test
    void frameworkFailuresUseTheContractCodesAndAlwaysTheThreeFieldBody() {
        int[] statuses = {400, 404, 405, 415, 500, 503};
        String[] codes = {"invalid_request", "not_found", "method_not_allowed", "unsupported_media_type", "internal_error",
            "internal_error"};
        int[] clientStatuses = {400, 404, 405, 415, 500, 500};
        for (int i = 0; i < statuses.length; i++) {
            JsonNode body = ApiJson.parseObject(ApiExceptionHandler.frameworkBody(statuses[i]));
            assertEquals(List.of("status", "error", "message"), names(body));
            assertEquals(clientStatuses[i], body.get("status").intValue());
            assertEquals(codes[i], body.get("error").stringValue());
            assertEquals(clientStatuses[i], ApiExceptionHandler.clientStatusFor(statuses[i]));
            assertEquals(codes[i], ApiExceptionHandler.codeFor(statuses[i]));
        }
        // any other 4xx is a request problem and keeps its status
        assertEquals("invalid_request", ApiExceptionHandler.codeFor(406));
        assertEquals(406, ApiExceptionHandler.clientStatusFor(406));
    }

    @Test
    void aDomainExceptionBecomesItsStatusCodeAndMessage() {
        ApiExceptionHandler handler = new ApiExceptionHandler();
        var response = handler.handleDomain(new DomainException(ErrorKind.UNPROCESSABLE, "insufficient_stock", "not enough P1"));
        assertEquals(422, response.getStatusCode().value());
        assertEquals("application/json", response.getHeaders().getContentType().toString());
        assertEquals("{\"status\":422,\"error\":\"insufficient_stock\",\"message\":\"not enough P1\"}", response.getBody());
        var notFound = handler.handleDomain(new DomainException(ErrorKind.NOT_FOUND, "order_not_found", "no such order"));
        assertEquals(404, notFound.getStatusCode().value());
        var conflict = handler.handleDomain(new DomainException(ErrorKind.CONFLICT, "invalid_transition", "not CONFIRMED"));
        assertEquals(409, conflict.getStatusCode().value());
    }

    @Test
    void anUnexpectedExceptionIs500InternalErrorWithoutAnyDetail() {
        ApiExceptionHandler handler = new ApiExceptionHandler();
        var response = handler.handleUnexpected(new IllegalStateException("secret detail at com.example.Internal"));
        assertEquals(500, response.getStatusCode().value());
        String body = response.getBody();
        assertEquals("internal_error", ApiJson.parseObject(body).get("error").stringValue());
        assertFalse(body.contains("secret"));
        assertFalse(body.contains("IllegalState"));
        assertFalse(body.contains("com.example"));
    }
}
