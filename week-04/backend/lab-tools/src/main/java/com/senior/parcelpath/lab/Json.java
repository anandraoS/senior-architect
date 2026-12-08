package com.senior.parcelpath.lab;

import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * JSON helpers of the lab tools on the Jackson 3 {@link JsonMapper}. GENERATED / NOT EXECUTED.
 *
 * <p>Parsing goes to plain {@code Map}/{@code List}/{@code String}/{@code Number}/{@code Boolean}/null trees instead of
 * {@code JsonNode}: the property order of an object is kept ({@code LinkedHashMap}), and the code does not depend on
 * the Jackson 3 accessor names of {@code JsonNode} (which changed between Jackson 2 and 3 and could not be checked
 * here). Jackson 3 exceptions ({@code tools.jackson.core.JacksonException}) are unchecked; callers catch
 * {@link RuntimeException}.
 */
final class Json {

    /** Shared immutable mapper with default settings. */
    static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    /**
     * Parses a JSON object into an insertion-ordered map.
     *
     * @throws IllegalArgumentException when the text is not a JSON object
     */
    @SuppressWarnings("unchecked")
    static Map<String, Object> parseObject(String text) {
        Object parsed = MAPPER.readValue(text, Map.class);
        if (!(parsed instanceof Map)) {
            throw new IllegalArgumentException("not a JSON object");
        }
        return (Map<String, Object>) parsed;
    }

    /** Serialises a value (map, list, record, string) to compact one-line JSON. */
    static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /** Serialises a value to UTF-8 JSON bytes. */
    static byte[] bytes(Object value) {
        return MAPPER.writeValueAsBytes(value);
    }

    /** Replaces every whitespace run by an underscore and cuts the text, so one value never breaks a key=value line. */
    static String oneToken(String text, int maxLength) {
        if (text == null) {
            return "null";
        }
        String flat = text.replaceAll("\\s+", "_");
        return flat.length() <= maxLength ? flat : flat.substring(0, maxLength);
    }
}
