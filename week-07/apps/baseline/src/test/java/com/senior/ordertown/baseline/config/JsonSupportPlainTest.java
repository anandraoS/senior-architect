package com.senior.ordertown.baseline.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Plain test (no Spring context) of {@link JsonSupport}: media type rule, error body shape and field order. */
class JsonSupportPlainTest {

    private static void assertUnsupported(String contentType) {
        ApiException e = assertThrows(ApiException.class, () -> JsonSupport.requireJsonContentType(contentType),
                String.valueOf(contentType));
        assertEquals(415, e.status());
        assertEquals("unsupported_media_type", e.code());
    }

    @Test
    void onlyJsonInUtf8IsAccepted() {
        JsonSupport.requireJsonContentType("application/json");
        JsonSupport.requireJsonContentType("Application/JSON");
        JsonSupport.requireJsonContentType("application/json; charset=utf-8");
        JsonSupport.requireJsonContentType("application/json;charset=\"UTF-8\"");
        assertUnsupported(null);
        assertUnsupported("text/plain");
        assertUnsupported("application/xml");
        assertUnsupported("application/json; charset=ISO-8859-1");
        assertUnsupported("application/jsonx");
    }

    @Test
    void theErrorBodyHasExactlyThreeFieldsInContractOrderAndWritingKeepsInsertionOrder() {
        assertEquals("{\"status\":422,\"error\":\"insufficient_stock\",\"message\":\"m\"}",
                JsonSupport.error(422, "insufficient_stock", "m"));

        Map<String, Object> notAlphabetical = new LinkedHashMap<>();
        notAlphabetical.put("zeta", 1);
        notAlphabetical.put("alpha", 2);
        assertEquals("{\"zeta\":1,\"alpha\":2}", JsonSupport.write(notAlphabetical));
    }

    @Test
    void strictParsingRejectsWhatTheContractRejects() {
        assertEquals(2, JsonSupport.parseObject("{\"a\":1,\"b\":2}".getBytes(StandardCharsets.UTF_8)).size());
        for (String bad : new String[] {"{\"a\":1,\"a\":2}", "{\"a\":1} 7", "[1]", "", "{"}) {
            ApiException e = assertThrows(ApiException.class,
                    () -> JsonSupport.parseObject(bad.getBytes(StandardCharsets.UTF_8)), bad);
            assertEquals("invalid_request", e.code(), bad);
        }
        assertTrue(JsonSupport.isIdentifier("C-100"));
        assertTrue(!JsonSupport.isIdentifier("C 100"));
        assertTrue(!JsonSupport.isIdentifier(null));
    }
}
