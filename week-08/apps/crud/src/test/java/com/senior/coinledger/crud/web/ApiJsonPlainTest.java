package com.senior.coinledger.crud.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.senior.coinledger.crud.LedgerException;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context) of {@link ApiJson}: strict reading, the command body shape, field order and the contract
 * error body. GENERATED / NOT EXECUTED.
 */
class ApiJsonPlainTest {

    private static List<String> names(JsonNode node) {
        List<String> names = new ArrayList<>();
        for (String name : node.propertyNames()) {
            names.add(name);
        }
        return names;
    }

    private static void assertInvalid(Executable action) {
        LedgerException e = assertThrows(LedgerException.class, action);
        assertEquals(400, e.status());
        assertEquals("invalid_request", e.code());
    }

    private static ApiJson.CommandBody command(String json) {
        return ApiJson.parseCommand(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void writeKeepsMapInsertionOrderAndNestedLists() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", "reset");
        map.put("b", List.of(1, 2));
        map.put("a", true);
        map.put("n", 70L);
        assertEquals("{\"status\":\"reset\",\"b\":[1,2],\"a\":true,\"n\":70}", ApiJson.write(map));
    }

    @Test
    void errorBodyHasExactlyThreeFieldsInContractOrderAndDefaultsTheMessage() {
        assertEquals("{\"status\":422,\"error\":\"insufficient_points\",\"message\":\"low\"}",
                ApiJson.error(422, "insufficient_points", "low"));
        JsonNode quoted = ApiJson.parseObject(ApiJson.error(400, "invalid_request", "say \"hi\""));
        assertEquals("say \"hi\"", quoted.get("message").stringValue());
        JsonNode defaulted = ApiJson.parseObject(ApiJson.error(404, "not_found", null));
        assertEquals(List.of("status", "error", "message"), names(defaulted));
        assertEquals(ApiJson.standardMessage("not_found"), defaulted.get("message").stringValue());
        assertEquals("the request failed", ApiJson.standardMessage("something_else"));
    }

    @Test
    void parseObjectAcceptsAnObjectAndRejectsEveryBadShape() {
        JsonNode root = ApiJson.parseObject("{\"commandId\":\"c-1\",\"points\":5}");
        assertTrue(root.isObject());
        assertEquals(List.of("commandId", "points"), names(root));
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
        byte[] atLimit = new byte[ApiJson.MAX_BODY_BYTES];
        Arrays.fill(atLimit, (byte) ' ');
        atLimit[0] = '{';
        atLimit[atLimit.length - 1] = '}';
        assertTrue(ApiJson.parseObject(atLimit).isObject());
        byte[] huge = new byte[ApiJson.MAX_BODY_BYTES + 1];
        Arrays.fill(huge, (byte) ' ');
        huge[0] = '{';
        huge[huge.length - 1] = '}';
        assertInvalid(() -> ApiJson.parseObject(huge));
    }

    @Test
    void readLimitedReadsAtMostTheLimitPlusOneByte() throws IOException {
        byte[] input = new byte[ApiJson.MAX_BODY_BYTES * 3];
        Arrays.fill(input, (byte) 'x');
        byte[] read = ApiJson.readLimited(new ByteArrayInputStream(input));
        assertEquals(ApiJson.MAX_BODY_BYTES + 1, read.length);
        byte[] small = "{}".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(small, ApiJson.readLimited(new ByteArrayInputStream(small)));
        assertEquals(0, ApiJson.readLimited(new ByteArrayInputStream(new byte[0])).length);
    }

    @Test
    void parseCommandAcceptsTheFullAndTheMinimalBodyInAnyPropertyOrder() {
        assertEquals(new ApiJson.CommandBody("c-0001", 100, "Welcome bonus", 2),
                command("{\"commandId\":\"c-0001\",\"points\":100,\"reason\":\"Welcome bonus\",\"expectedVersion\":2}"));
        ApiJson.CommandBody minimal = command("{\"points\":5,\"commandId\":\"x\"}");
        assertEquals("x", minimal.commandId());
        assertEquals(5, minimal.points());
        assertNull(minimal.reason());
        assertNull(minimal.expectedVersion());
        assertEquals(0, command("{\"commandId\":\"x\",\"points\":1,\"expectedVersion\":0}").expectedVersion());
        assertEquals(Integer.MAX_VALUE,
                command("{\"commandId\":\"x\",\"points\":1,\"expectedVersion\":2147483647}").expectedVersion());
    }

    @Test
    void parseCommandLeavesThePointsRangeToTheService() {
        assertEquals(0, command("{\"commandId\":\"x\",\"points\":0}").points());
        assertEquals(-5, command("{\"commandId\":\"x\",\"points\":-5}").points());
        assertEquals(2_000_000, command("{\"commandId\":\"x\",\"points\":2000000}").points());
        assertEquals(Long.MAX_VALUE, command("{\"commandId\":\"x\",\"points\":9223372036854775807}").points());
    }

    @Test
    void parseCommandRejectsEveryBadShape() {
        String long65 = "x".repeat(65);
        String long41 = "x".repeat(41);
        String[] bad = {
            "", "[]", "not json", "{}", "{\"commandId\":\"c1\"}", "{\"points\":10}", "{\"CommandId\":\"c1\",\"points\":1}",
            "{\"commandId\":\"c1\",\"points\":\"100\"}", "{\"commandId\":\"c1\",\"points\":100.5}",
            "{\"commandId\":\"c1\",\"points\":1e2}", "{\"commandId\":\"c1\",\"points\":100.0}",
            "{\"commandId\":\"c1\",\"points\":null}", "{\"commandId\":\"c1\",\"points\":true}",
            "{\"commandId\":\"c1\",\"points\":[1]}", "{\"commandId\":\"c1\",\"points\":9223372036854775808}",
            "{\"commandId\":5,\"points\":1}", "{\"commandId\":null,\"points\":1}", "{\"commandId\":\"\",\"points\":1}",
            "{\"commandId\":\"bad id\",\"points\":1}", "{\"commandId\":\"a.b\",\"points\":1}",
            "{\"commandId\":\"" + long65 + "\",\"points\":1}",
            "{\"commandId\":\"c1\",\"points\":1,\"reason\":null}", "{\"commandId\":\"c1\",\"points\":1,\"reason\":5}",
            "{\"commandId\":\"c1\",\"points\":1,\"reason\":\"\"}", "{\"commandId\":\"c1\",\"points\":1,\"reason\":\"a;b\"}",
            "{\"commandId\":\"c1\",\"points\":1,\"reason\":\"" + long41 + "\"}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":\"1\"}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":-1}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":1.5}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":null}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":2147483648}",
            "{\"commandId\":\"c1\",\"points\":1,\"extra\":1}",
            "{\"commandId\":\"c1\",\"points\":1,\"points\":2}",
            "{\"commandId\":\"c1\",\"commandId\":\"c2\",\"points\":1}",
            "{\"commandId\":\"c1\",\"points\":1} x", "{\"commandId\":\"c1\",\"points\":1}{}"
        };
        for (String body : bad) {
            assertInvalid(() -> command(body));
        }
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
            ApiJson.requireJsonUtf8(value);
        }
        for (String value : bad) {
            assertFalse(ApiJson.isJsonUtf8(value), "should refuse " + value);
            LedgerException e = assertThrows(LedgerException.class, () -> ApiJson.requireJsonUtf8(value));
            assertEquals(415, e.status());
            assertEquals("unsupported_media_type", e.code());
        }
    }
}
