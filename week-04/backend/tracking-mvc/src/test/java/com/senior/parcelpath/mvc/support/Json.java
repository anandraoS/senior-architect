package com.senior.parcelpath.mvc.support;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Jackson 3 helpers for the tests ({@code tools.jackson.*}; the mapper is immutable and thread safe). Text is read with
 * {@code convertValue(node, String.class)} so the tests do not depend on the accessor names that changed between Jackson 2
 * and 3 ({@code asText} / {@code asString}).
 */
public final class Json {

    public static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    /** Parses a JSON document; a parse failure is an unchecked JacksonException. */
    public static JsonNode tree(String json) {
        return MAPPER.readTree(json);
    }

    /** The string value of a node, or null for a JSON null or a missing node. */
    public static String text(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        return MAPPER.convertValue(node, String.class);
    }

    /** The string value of a property of an object node, or null. */
    public static String str(JsonNode node, String property) {
        return text(node.path(property));
    }

    /** The int value of a property of an object node (0 when absent). */
    public static int num(JsonNode node, String property) {
        return node.path(property).intValue();
    }
}
