package com.senior.payplay.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The strict flat-object parser used for webhook bodies: attacker-controlled input, so everything else is rejected. */
class StrictJsonTest {

    private static Map<String, String> parse(String json) {
        return StrictJson.parseStringObject(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void parsesAFlatObjectOfStringsWithWhitespaceAndEscapes() {
        Map<String, String> m = parse(" {\n \"a\" : \"x\" ,\t\"b\":\"q\\\"\\\\\\/\\n\\u0041\" , \"c\":\"\" }\r\n");
        assertEquals(3, m.size());
        assertEquals("x", m.get("a"));
        assertEquals("q\"\\/\nA", m.get("b"));
        assertEquals("", m.get("c"));
        assertEquals(Map.of(), parse("{}"));
    }

    @Test
    void rejectsEverythingThatIsNotExactlyThatShape() {
        List<String> bad = List.of("", " ", "null", "[]", "\"x\"", "{", "{\"a\"}", "{\"a\":}", "{\"a\":1}", "{\"a\":true}",
                "{\"a\":null}", "{\"a\":[\"x\"]}", "{\"a\":{\"b\":\"c\"}}", "{'a':'b'}", "{a:\"b\"}", "{\"a\":\"b\",}",
                "{\"a\":\"b\"}{\"c\":\"d\"}", "{\"a\":\"b\"} x", "{\"a\":\"b\",\"a\":\"c\"}", "{\"a\":\"b\" \"c\":\"d\"}",
                "{\"a\":\"\\x\"}", "{\"a\":\"\\u12G4\"}", "{\"a\":\"unterminated}", "{\"a\":\"tab\there\"}",
                "\uFEFF{\"a\":\"b\"}");
        for (String json : bad) {
            assertThrows(IllegalArgumentException.class, () -> parse(json), json);
        }
    }

    @Test
    void rejectsNullAndInvalidUtf8() {
        assertThrows(IllegalArgumentException.class, () -> StrictJson.parseStringObject(null));
        byte[] invalid = {'{', '"', 'a', '"', ':', '"', (byte) 0xC3, (byte) 0x28, '"', '}'};
        assertThrows(IllegalArgumentException.class, () -> StrictJson.parseStringObject(invalid));
    }
}
