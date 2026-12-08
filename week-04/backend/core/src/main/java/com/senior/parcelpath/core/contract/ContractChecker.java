package com.senior.parcelpath.core.contract;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Consumer-driven contract check with a tolerant reader (brief section 3.9).
 *
 * <p>A contract file lists only the fields a consumer depends on:
 * {@code {"name":"partner-v1-tracking","required":{"parcelId":"string","lastEvent":"object","lastEvent.seq":"integer",
 * "items[].seq":"integer","nextCursor":"nullable-string"}}}. A dotted key descends into objects, {@code name[].field}
 * checks that field in every element of the array (an empty array passes). Types: {@code string}, {@code integer},
 * {@code object}, {@code array}, {@code nullable-string} (a string or JSON null; the property must still be present).
 * Properties of the actual document that the contract does not mention are ignored: that is what lets a provider add
 * fields without breaking old consumers, while renaming, retyping or removing a required field is reported.</p>
 *
 * <p>JSON is parsed into plain Java values (maps, lists, strings, numbers, null), so a JSON number such as 1.0 is
 * not an {@code integer}.</p>
 */
public final class ContractChecker {

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private ContractChecker() {
    }

    /**
     * Checks an actual JSON document against a consumer contract.
     *
     * @param contractJson the contract file content
     * @param actualJson   the response body to check
     * @return one human-readable failure text per missing or wrongly typed field; empty when the contract holds.
     *         Invalid JSON in either argument gives a single failure text; this method never throws.
     */
    public static List<String> check(String contractJson, String actualJson) {
        List<String> failures = new ArrayList<>();
        Object contract;
        Object actual;
        try {
            contract = parse(contractJson);
        } catch (IllegalArgumentException e) {
            failures.add("contract is not valid JSON");
            return failures;
        }
        try {
            actual = parse(actualJson);
        } catch (IllegalArgumentException e) {
            failures.add("actual response is not valid JSON");
            return failures;
        }
        if (!(contract instanceof Map<?, ?> contractMap) || !(contractMap.get("required") instanceof Map<?, ?> required)) {
            failures.add("contract has no \"required\" object");
            return failures;
        }
        String name = contractMap.get("name") instanceof String s && !s.isBlank() ? s : "contract";
        Set<String> declared = new HashSet<>();
        for (Object key : required.keySet()) {
            declared.add(String.valueOf(key));
        }
        for (Map.Entry<?, ?> entry : required.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (!(entry.getValue() instanceof String type)) {
                failures.add("[" + name + "] " + key + ": contract type must be a string");
                continue;
            }
            if (!isKnownType(type)) {
                failures.add("[" + name + "] " + key + ": unknown contract type '" + type + "'");
                continue;
            }
            String[] segments = key.split("\\.", -1);
            walk(name, actual, segments, 0, key, "", type, declared, failures);
        }
        return failures;
    }

    /**
     * Parses JSON into plain Java values (shared with {@link HttpContractSuite}).
     *
     * @param json the JSON text
     * @return a Map, List, String, Number, Boolean or {@code null} (for the JSON literal null)
     * @throws IllegalArgumentException when the text is {@code null} or not valid JSON
     */
    static Object parse(String json) {
        if (json == null) {
            throw new IllegalArgumentException("json is null");
        }
        try {
            return MAPPER.readValue(json, Object.class);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("invalid JSON (" + e.getClass().getSimpleName() + ")", e);
        }
    }

    /**
     * Follows a path of property names through nested maps.
     *
     * @return the value, or {@code null} when a step is missing or not an object (also for a JSON null)
     */
    static Object at(Object node, String... path) {
        Object current = node;
        for (String step : path) {
            if (current instanceof Map<?, ?> map) {
                current = map.get(step);
            } else {
                return null;
            }
        }
        return current;
    }

    /** Tells whether {@code node} is an object that contains the property, even when its value is JSON null. */
    static boolean has(Object node, String key) {
        return node instanceof Map<?, ?> map && map.containsKey(key);
    }

    private static boolean isKnownType(String type) {
        return switch (type) {
            case "string", "integer", "object", "array", "nullable-string" -> true;
            default -> false;
        };
    }

    /**
     * Resolves segment {@code index} of the key against {@code current}. {@code shown} is the path printed in failures.
     * When an intermediate property is missing and that intermediate path is itself a declared key, the failure is
     * reported by that key and skipped here, so a removed object is not reported twice.
     */
    private static void walk(String name, Object current, String[] segments, int index, String key, String shown,
                             String type, Set<String> declared, List<String> failures) {
        String segment = segments[index];
        boolean array = segment.endsWith("[]");
        String property = array ? segment.substring(0, segment.length() - 2) : segment;
        String path = shown.isEmpty() ? property : shown + "." + property;
        boolean last = index == segments.length - 1;

        if (!(current instanceof Map<?, ?> map)) {
            failures.add("[" + name + "] " + (shown.isEmpty() ? "(root)" : shown) + ": expected object but got "
                    + typeName(current));
            return;
        }
        if (property.isEmpty()) {
            failures.add("[" + name + "] " + key + ": contract key has an empty segment");
            return;
        }
        boolean reportHere = last || !declared.contains(declaredPrefix(segments, index));
        if (!map.containsKey(property)) {
            if (reportHere) {
                failures.add("[" + name + "] " + path + ": missing field (expected " + (last ? type : "object") + ")");
            }
            return;
        }
        Object value = map.get(property);
        if (array) {
            if (!(value instanceof List<?> list)) {
                if (reportHere) {
                    failures.add("[" + name + "] " + path + ": expected array but got " + typeName(value));
                }
                return;
            }
            for (int i = 0; i < list.size(); i++) {
                String elementPath = path + "[" + i + "]";
                if (last) {
                    checkType(name, elementPath, list.get(i), type, failures);
                } else {
                    walk(name, list.get(i), segments, index + 1, key, elementPath, type, declared, failures);
                }
            }
            return;
        }
        if (last) {
            checkType(name, path, value, type, failures);
        } else {
            walk(name, value, segments, index + 1, key, path, type, declared, failures);
        }
    }

    /** The contract key that describes the property at {@code index} itself (segments up to it, without "[]"). */
    private static String declaredPrefix(String[] segments, int index) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i <= index; i++) {
            if (i > 0) {
                sb.append('.');
            }
            String segment = segments[i];
            if (i == index && segment.endsWith("[]")) {
                segment = segment.substring(0, segment.length() - 2);
            }
            sb.append(segment);
        }
        return sb.toString();
    }

    private static void checkType(String name, String path, Object value, String type, List<String> failures) {
        boolean ok = switch (type) {
            case "string" -> value instanceof String;
            case "integer" -> value instanceof Integer || value instanceof Long || value instanceof BigInteger;
            case "object" -> value instanceof Map<?, ?>;
            case "array" -> value instanceof List<?>;
            case "nullable-string" -> value == null || value instanceof String;
            default -> false;
        };
        if (!ok) {
            failures.add("[" + name + "] " + path + ": expected " + type + " but got " + typeName(value));
        }
    }

    private static String typeName(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String) {
            return "string";
        }
        if (value instanceof Integer || value instanceof Long || value instanceof BigInteger) {
            return "integer";
        }
        if (value instanceof Number) {
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof Map<?, ?>) {
            return "object";
        }
        if (value instanceof List<?>) {
            return "array";
        }
        return value.getClass().getSimpleName();
    }
}
