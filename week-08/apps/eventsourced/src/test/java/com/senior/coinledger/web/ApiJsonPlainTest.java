package com.senior.coinledger.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context) of {@link ApiJson}: strict reading, field order, the contract error body and the content type
 * rule. GENERATED / NOT EXECUTED.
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
        ApiException e = assertThrows(ApiException.class, action::run);
        assertEquals(400, e.status());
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
        assertEquals("{\"status\":422,\"error\":\"insufficient_points\",\"message\":\"no points\"}",
                ApiJson.error(422, "insufficient_points", "no points"));
        JsonNode quoted = ApiJson.parseObject(ApiJson.error(400, "invalid_request", "say \"hi\""));
        assertEquals("say \"hi\"", quoted.get("message").stringValue());
        JsonNode defaulted = ApiJson.parseObject(ApiJson.error(404, "not_found", null));
        assertEquals(List.of("status", "error", "message"), names(defaulted));
        assertEquals(ApiJson.standardMessage("not_found"), defaulted.get("message").stringValue());
        assertEquals("the request failed", ApiJson.standardMessage("something_else"));
    }

    @Test
    void everyContractErrorCodeHasItsOwnStandardMessage() {
        String[] codes = {
            "not_found", "method_not_allowed", "unsupported_media_type", "invalid_request", "internal_error",
            "forbidden_host", "lab_header_required", "member_not_found", "invalid_points", "insufficient_points",
            "command_conflict", "version_not_found", "event_not_found", "snapshot_not_found"
        };
        for (String code : codes) {
            assertFalse("the request failed".equals(ApiJson.standardMessage(code)), "no message for " + code);
        }
        assertTrue(ApiJson.versionConflictMessage(7).contains("7"));
    }

    @Test
    void parseObjectAcceptsAnObject() {
        JsonNode root = ApiJson.parseObject("{\"commandId\":\"c-1\",\"points\":100}");
        assertTrue(root.isObject());
        assertEquals(List.of("commandId", "points"), names(root));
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
        Arrays.fill(huge, (byte) ' ');
        assertInvalid(() -> ApiJson.parseObject(huge));
        byte[] exactlyAtTheLimit = new byte[ApiJson.MAX_BODY_BYTES];
        Arrays.fill(exactlyAtTheLimit, (byte) ' ');
        System.arraycopy("{}".getBytes(StandardCharsets.UTF_8), 0, exactlyAtTheLimit, 0, 2);
        assertTrue(ApiJson.parseObject(exactlyAtTheLimit).isObject());
    }

    @Test
    void readBodyNeverReadsMoreThanTheLimitPlusOneByte() throws IOException {
        byte[] endless = new byte[ApiJson.MAX_BODY_BYTES * 4];
        Arrays.fill(endless, (byte) 'x');
        assertEquals(ApiJson.MAX_BODY_BYTES + 1, ApiJson.readBody(new ByteArrayInputStream(endless)).length);
        assertEquals(3, ApiJson.readBody(new ByteArrayInputStream(new byte[3])).length);
    }

    @Test
    void requiredAndOptionalTextAcceptStringsOnly() {
        JsonNode root = ApiJson.parseObject("{\"s\":\"C-100\",\"n\":2,\"b\":true,\"z\":null,\"o\":{},\"a\":[]}");
        assertEquals("C-100", ApiJson.requiredText(root, "s"));
        assertEquals("C-100", ApiJson.optionalText(root, "s"));
        assertNull(ApiJson.optionalText(root, "missing"));
        for (String field : new String[] {"n", "b", "z", "o", "a", "missing"}) {
            assertInvalid(() -> ApiJson.requiredText(root, field));
        }
        for (String field : new String[] {"n", "b", "z", "o", "a"}) {
            assertInvalid(() -> ApiJson.optionalText(root, field));
        }
    }

    @Test
    void requiredLongAcceptsOnlyIntegralNumbersThatFitALong() {
        JsonNode good = ApiJson.parseObject("{\"a\":100,\"b\":0,\"c\":-1,\"d\":9223372036854775807}");
        assertEquals(100L, ApiJson.requiredLong(good, "a"));
        assertEquals(0L, ApiJson.requiredLong(good, "b"));
        assertEquals(-1L, ApiJson.requiredLong(good, "c"));
        assertEquals(Long.MAX_VALUE, ApiJson.requiredLong(good, "d"));
        String[] bad = {
            "{\"q\":\"100\"}", "{\"q\":100.5}", "{\"q\":100.0}", "{\"q\":1e2}", "{\"q\":9223372036854775808}",
            "{\"q\":true}", "{\"q\":null}", "{\"q\":[100]}", "{\"x\":100}"
        };
        for (String body : bad) {
            JsonNode root = ApiJson.parseObject(body);
            assertInvalid(() -> ApiJson.requiredLong(root, "q"));
        }
    }

    @Test
    void optionalNonNegativeIntAcceptsOnlyIntegralNumbersFromZeroThatFitAnInt() {
        JsonNode good = ApiJson.parseObject("{\"a\":0,\"b\":2,\"c\":2147483647}");
        assertEquals(0, ApiJson.optionalNonNegativeInt(good, "a"));
        assertEquals(2, ApiJson.optionalNonNegativeInt(good, "b"));
        assertEquals(Integer.MAX_VALUE, ApiJson.optionalNonNegativeInt(good, "c"));
        assertNull(ApiJson.optionalNonNegativeInt(good, "missing"));
        String[] bad = {
            "{\"q\":\"2\"}", "{\"q\":2.5}", "{\"q\":1e2}", "{\"q\":-1}", "{\"q\":2147483648}", "{\"q\":true}",
            "{\"q\":null}", "{\"q\":[2]}"
        };
        for (String body : bad) {
            JsonNode root = ApiJson.parseObject(body);
            assertInvalid(() -> ApiJson.optionalNonNegativeInt(root, "q"));
        }
    }

    @Test
    void unknownFieldsAreRefused() {
        JsonNode root = ApiJson.parseObject("{\"commandId\":\"c\",\"extra\":1}");
        assertInvalid(() -> ApiJson.requireOnlyFields(root, Set.of("commandId", "points")));
        ApiJson.requireOnlyFields(root, Set.of("commandId", "extra"));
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
