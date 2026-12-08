package com.senior.payplay.lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests of the hand-written JSON scanner and quoting. GENERATED / NOT EXECUTED. */
class JsonTest {

    @Test
    void readsOnlyTopLevelPropertiesAndIgnoresNestedAndArrayContent() {
        String json = "{ \"nested\": {\"paymentId\":\"PAY-999999\",\"n\":5}, \"list\":[{\"paymentId\":\"PAY-888888\"}],"
                + " \"paymentId\" : \"PAY-000001\", \"amount\":99900, \"neg\":-7, \"frac\":1.5, \"flag\":true }";
        assertEquals("PAY-000001", Json.stringValue(json, "paymentId"));
        assertEquals(99900L, Json.integerValue(json, "amount"));
        assertEquals(-7L, Json.integerValue(json, "neg"));
        assertNull(Json.integerValue(json, "n"), "n exists only inside the nested object");
        assertNull(Json.integerValue(json, "frac"), "a fraction is not an integer");
        assertNull(Json.stringValue(json, "flag"), "a boolean is not a string");
        assertNull(Json.stringValue(json, "missing"));
        assertNull(Json.stringValue(null, "x"));
        assertNull(Json.stringValue("not json", "x"));
        assertNull(Json.stringValue("{\"a\":\"unterminated", "a"));
    }

    @Test
    void decodesEscapesAndNeverMistakesAStringValueForAKey() {
        String json = "{\"message\":\"say \\\"hi\\\"\\n\\u0041\",\"decoy\":\"status\",\"status\":\"OK\"}";
        assertEquals("say \"hi\"\nA", Json.stringValue(json, "message"));
        assertEquals("OK", Json.stringValue(json, "status"), "the string value \"status\" is not a key");
    }

    @Test
    void quoteEscapesQuotesBackslashesAndControlCharacters() {
        assertEquals("\"plain\"", Json.quote("plain"));
        assertEquals("\"a\\\"b\\\\c\"", Json.quote("a\"b\\c"));
        assertEquals("\"line1\\nline2\\t\"", Json.quote("line1\nline2\t"));
        assertEquals("\"\\u0001\"", Json.quote("\u0001"));
        assertEquals("null", Json.quote(null));
        // a quoted value can be read back unchanged
        String text = "x\"y\\z\n";
        assertEquals(text, Json.stringValue("{\"k\":" + Json.quote(text) + "}", "k"));
    }
}
