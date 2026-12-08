package com.senior.ordertown.shared.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context) of {@link ApiJson}: strict reading, field order and the contract error body.
 * GENERATED / NOT EXECUTED.
 */
class ApiJsonPlainTest {

    /** A record whose declaration order is deliberately not alphabetical. */
    public record Sample(String zeta, int alpha, long middle) {
    }

    private static List<String> names(JsonNode node) {
        List<String> names = new ArrayList<>();
        for (String name : node.propertyNames()) {
            names.add(name);
        }
        return names;
    }

    private static void assertInvalid(Runnable action) {
        DomainException e = assertThrows(DomainException.class, action::run);
        assertEquals(ErrorKind.INVALID, e.kind());
        assertEquals("invalid_request", e.code());
    }

    @Test
    void writeKeepsRecordDeclarationOrder() {
        assertEquals("{\"zeta\":\"z\",\"alpha\":1,\"middle\":2}", ApiJson.write(new Sample("z", 1, 2L)));
    }

    @Test
    void writeKeepsMapInsertionOrderAndNestedLists() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", "reset");
        map.put("b", List.of(1, 2));
        map.put("a", true);
        assertEquals("{\"status\":\"reset\",\"b\":[1,2],\"a\":true}", ApiJson.write(map));
    }

    @Test
    void errorBodyHasExactlyThreeFieldsInContractOrderAndDefaultsTheMessage() {
        assertEquals("{\"status\":422,\"error\":\"insufficient_stock\",\"message\":\"no stock\"}",
                ApiJson.error(422, "insufficient_stock", "no stock"));
        JsonNode quoted = ApiJson.parseObject(ApiJson.error(400, "invalid_request", "say \"hi\""));
        assertEquals("say \"hi\"", quoted.get("message").stringValue());
        JsonNode defaulted = ApiJson.parseObject(ApiJson.error(404, "not_found", null));
        assertEquals(List.of("status", "error", "message"), names(defaulted));
        assertEquals(ApiJson.standardMessage("not_found"), defaulted.get("message").stringValue());
        assertEquals("the request failed", ApiJson.standardMessage("something_else"));
    }

    @Test
    void parseObjectAcceptsAnObject() {
        JsonNode root = ApiJson.parseObject("{\"customerId\":\"C-100\",\"lines\":[]}");
        assertTrue(root.isObject());
        assertEquals(List.of("customerId", "lines"), names(root));
    }

    @Test
    void parseObjectRejectsEveryBadShape() {
        String[] bad = {
            "", "   ", "{", "}", "[]", "[{}]", "\"text\"", "1", "null", "true",
            "{} {}", "{} x", "{\"a\":1}{\"a\":1}", "{\"a\":1,\"a\":2}", "{\"a\":{\"b\":1,\"b\":2}}", "{'a':1}", "{\"a\":}"
        };
        for (String body : bad) {
            assertInvalid(() -> ApiJson.parseObject(body));
        }
        assertInvalid(() -> ApiJson.parseObject((String) null));
    }

    @Test
    void parseObjectFromBytesRejectsBadUtf8EmptyAndOversizeBodies() {
        assertTrue(ApiJson.parseObject("{\"a\":1}".getBytes(StandardCharsets.UTF_8)).isObject());
        assertTrue(ApiJson.parseObject("{\"a\":\"é\"}".getBytes(StandardCharsets.UTF_8)).isObject());
        assertInvalid(() -> ApiJson.parseObject(new byte[] {'{', (byte) 0xff, '}'}));
        assertInvalid(() -> ApiJson.parseObject(new byte[0]));
        assertInvalid(() -> ApiJson.parseObject((byte[]) null));
        byte[] huge = new byte[ApiJson.MAX_BODY_BYTES + 1];
        java.util.Arrays.fill(huge, (byte) ' ');
        assertInvalid(() -> ApiJson.parseObject(huge));
    }

    @Test
    void requiredTextAcceptsStringsOnly() {
        JsonNode root = ApiJson.parseObject("{\"s\":\"C-100\",\"n\":2,\"b\":true,\"z\":null,\"o\":{},\"a\":[]}");
        assertEquals("C-100", ApiJson.requiredText(root, "s"));
        for (String field : new String[] {"n", "b", "z", "o", "a", "missing"}) {
            assertInvalid(() -> ApiJson.requiredText(root, field));
        }
    }

    @Test
    void requiredIntAcceptsOnlyIntegralNumbersThatFitAnInt() {
        JsonNode good = ApiJson.parseObject("{\"a\":2,\"b\":0,\"c\":-1,\"d\":2147483647}");
        assertEquals(2, ApiJson.requiredInt(good, "a"));
        assertEquals(0, ApiJson.requiredInt(good, "b"));
        assertEquals(-1, ApiJson.requiredInt(good, "c"));
        assertEquals(Integer.MAX_VALUE, ApiJson.requiredInt(good, "d"));
        String[] bad = {
            "{\"q\":\"2\"}", "{\"q\":2.5}", "{\"q\":2.0}", "{\"q\":1e2}", "{\"q\":3000000000}", "{\"q\":true}",
            "{\"q\":null}", "{\"q\":[2]}", "{\"x\":2}"
        };
        for (String body : bad) {
            JsonNode root = ApiJson.parseObject(body);
            assertInvalid(() -> ApiJson.requiredInt(root, "q"));
        }
    }

    @Test
    void requiredArrayAndUnknownFieldChecks() {
        JsonNode root = ApiJson.parseObject("{\"lines\":[{}],\"extra\":1,\"name\":\"x\"}");
        assertEquals(1, ApiJson.requiredArray(root, "lines").size());
        assertInvalid(() -> ApiJson.requiredArray(root, "name"));
        assertInvalid(() -> ApiJson.requiredArray(root, "missing"));
        assertInvalid(() -> ApiJson.requireOnlyFields(root, Set.of("lines", "name")));
        ApiJson.requireOnlyFields(root, Set.of("lines", "name", "extra"));
    }

    @Test
    void timestampIsUtcIsoWithSecondsOnly() {
        assertEquals("2026-03-04T05:06:07Z", ApiJson.timestamp(Instant.parse("2026-03-04T05:06:07.987654Z")));
        assertEquals("1970-01-01T00:00:00Z", ApiJson.timestamp(Instant.EPOCH));
    }

    @Test
    void contentTypeMustBeJsonAndCharsetMustBeUtf8() {
        String[] good = {
            "application/json", "APPLICATION/JSON", "application/json;charset=UTF-8", "application/json; charset=utf-8",
            "application/json; charset=\"utf-8\"", "application/json;foo=bar"
        };
        String[] bad = {
            null, "", "text/plain", "application/jsonx", "application/xml", "application/json;charset=ISO-8859-1",
            "application/json; charset=utf-16", "multipart/form-data"
        };
        for (String value : good) {
            assertTrue(ApiJson.isJsonUtf8(value), "should accept " + value);
        }
        for (String value : bad) {
            assertFalse(ApiJson.isJsonUtf8(value), "should refuse " + value);
        }
    }
}
