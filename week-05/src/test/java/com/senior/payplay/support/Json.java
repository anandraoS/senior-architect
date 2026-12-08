package com.senior.payplay.support;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Jackson 3 helpers for the tests ({@code tools.jackson.*}; the mapper is immutable and thread safe). Text is read with
 * {@code convertValue(node, String.class)} so the tests do not depend on accessor names that changed between Jackson 2 and 3.
 */
public final class Json {

    /** A plain mapper for reading responses (the tests assert on the text where property order matters). */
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

    /** The long value of a property of an object node (0 when absent). */
    public static long num(JsonNode node, String property) {
        return node.path(property).longValue();
    }

    /** The string value at a dotted path such as {@code payment.status}, or null. */
    public static String at(String json, String dottedPath) {
        JsonNode node = tree(json);
        for (String part : dottedPath.split("\\.")) {
            node = node.path(part);
        }
        return text(node);
    }

    /** The property names of an object node, in document order. */
    public static java.util.List<String> names(JsonNode node) {
        return new java.util.ArrayList<>(node.propertyNames());
    }
}
