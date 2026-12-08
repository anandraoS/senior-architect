package com.senior.ordertown.contract;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tiny Jackson 3 reading helper of the contract suites ({@code tools.jackson.*}; no Spring import).
 *
 * <p>Public (unlike its Week 06 ancestor) so that the behaviour tests of the apps ({@code ModularBehaviourTest},
 * {@code BaselineFlawTest}) can read responses the same way. The suites assert the order of fields on the RAW response
 * text where the contract fixes it; this helper only reads values. Text is read through
 * {@code convertValue(node, String.class)} so the suite does not depend on accessor names that changed between
 * Jackson 2 and 3. A parse failure is an unchecked {@code JacksonException}, which fails the test.
 */
public final class Json {

    /** A plain, immutable, thread-safe mapper used only for reading responses. */
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    /** Parses a JSON document into a tree. */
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

    /**
     * The long value of a property of an object node, or {@link Long#MIN_VALUE} when it is absent or not a number
     * (Jackson 3's no-argument {@code longValue()} throws for a non-numeric node; a sentinel lets the assertion print
     * its own message and can never equal a contract value).
     */
    public static long num(JsonNode node, String property) {
        return node.path(property).longValue(Long.MIN_VALUE);
    }

    /** The boolean value of a property of an object node (false when absent or not boolean). */
    public static boolean bool(JsonNode node, String property) {
        return node.path(property).booleanValue(false);
    }

    /** The property names of an object node in document order. */
    public static List<String> names(JsonNode node) {
        return new ArrayList<>(node.propertyNames());
    }
}
