package com.senior.ordertown.baseline.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.config.ApiException;

/**
 * Plain test (no Spring context) of the strict request reading of {@link OrderController#parse}: the same shape rules as the
 * modular app (malformed JSON, trailing tokens, duplicate or unknown properties, wrong types, non-integral or out-of-range
 * numbers, bad ids, an empty body are all 400 {@code invalid_request}; the VALUES are judged later by the service).
 */
class OrderRequestParsingPlainTest {

    private static final String OK_LINE = "{\"productId\":\"P1\",\"quantity\":2}";

    private static OrderController.PlaceRequest parse(String json) {
        return OrderController.parse(json.getBytes(StandardCharsets.UTF_8));
    }

    private static void assertInvalid(String json) {
        ApiException e = assertThrows(ApiException.class, () -> parse(json), "should be rejected: " + json);
        assertEquals(400, e.status(), json);
        assertEquals("invalid_request", e.code(), json);
    }

    @Test
    void aWellFormedBodyIsParsedAndAnEmptyLineListIsShapeValid() {
        OrderController.PlaceRequest request = parse("{\"customerId\":\"C-100\",\"lines\":[" + OK_LINE + "]}");
        assertEquals("C-100", request.customerId());
        assertEquals(1, request.lines().size());
        assertEquals("P1", request.lines().get(0).getProductId());
        assertEquals(2, request.lines().get(0).getQuantity());
        // zero lines is a VALUE problem (422 invalid_lines in the service), not a shape problem
        assertEquals(0, parse("{\"customerId\":\"C-100\",\"lines\":[]}").lines().size());
        // a quantity of 0 or 101 is also only a value problem
        assertEquals(0, parse("{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":0}]}")
                .lines().get(0).getQuantity());
    }

    @Test
    void malformedEmptyAndNonObjectBodiesAreInvalid() {
        assertInvalid("");
        assertInvalid("   ");
        assertInvalid("{");
        assertInvalid("not json");
        assertInvalid("[]");
        assertInvalid("null");
        assertInvalid("\"text\"");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[" + OK_LINE + "]} {}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[" + OK_LINE + "]}x");
    }

    @Test
    void duplicateUnknownAndMissingPropertiesAreInvalid() {
        assertInvalid("{\"customerId\":\"C-100\",\"customerId\":\"C-101\",\"lines\":[" + OK_LINE + "]}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[" + OK_LINE + "],\"extra\":1}");
        assertInvalid("{\"lines\":[" + OK_LINE + "]}");
        assertInvalid("{\"customerId\":\"C-100\"}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\"}]}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[{\"quantity\":2}]}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2,\"price\":1}]}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"productId\":\"P2\",\"quantity\":2}]}");
    }

    @Test
    void wrongTypesAndNonIntegralOrHugeQuantitiesAreInvalid() {
        String head = "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":";
        assertInvalid(head + "\"2\"}]}");
        assertInvalid(head + "2.5}]}");
        assertInvalid(head + "2.0}]}");
        assertInvalid(head + "1e2}]}");
        assertInvalid(head + "3000000000}]}");
        assertInvalid(head + "null}]}");
        assertInvalid(head + "true}]}");
        assertInvalid("{\"customerId\":100,\"lines\":[" + OK_LINE + "]}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":\"none\"}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[\"P1\"]}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[{\"productId\":1,\"quantity\":2}]}");
    }

    @Test
    void idsMustMatchThePattern() {
        assertInvalid("{\"customerId\":\"C 100\",\"lines\":[" + OK_LINE + "]}");
        assertInvalid("{\"customerId\":\"\",\"lines\":[" + OK_LINE + "]}");
        assertInvalid("{\"customerId\":\"" + "C".repeat(33) + "\",\"lines\":[" + OK_LINE + "]}");
        assertInvalid("{\"customerId\":\"C-100\\n\",\"lines\":[" + OK_LINE + "]}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P_1\",\"quantity\":2}]}");
        assertInvalid("{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"\",\"quantity\":2}]}");
        assertEquals("C".repeat(32),
                parse("{\"customerId\":\"" + "C".repeat(32) + "\",\"lines\":[" + OK_LINE + "]}").customerId());
    }

    @Test
    void invalidUtf8BytesAreInvalid() {
        byte[] bad = {'{', '"', 'a', '"', ':', '"', (byte) 0xC3, (byte) 0x28, '"', '}'};
        ApiException e = assertThrows(ApiException.class, () -> OrderController.parse(bad));
        assertEquals("invalid_request", e.code());
    }
}
