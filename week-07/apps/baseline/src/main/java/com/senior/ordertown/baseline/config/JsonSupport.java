package com.senior.ordertown.baseline.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Web plumbing (area {@code other}): strict JSON reading and writing for the whole baseline (Jackson 3, no Spring type).
 * <ul>
 *   <li>Property order is insertion or declaration order: Jackson 3 sorts alphabetically by default, which is switched off
 *       because the contract fixes the field order.</li>
 *   <li>Reading rejects duplicate property names and trailing tokens; the body is parsed here, not by Spring's converter.</li>
 *   <li>Timestamps are Strings, so no time module is needed.</li>
 * </ul>
 * BASELINE FLAW: this static helper is reached from controllers, models and the exception handler alike (a grab-bag
 * utility). The modular app has the same helper ({@code ApiJson}) but only in its shared web package, and its domain code
 * never uses it.
 */
public final class JsonSupport {

    /** Largest accepted body; an order request is far below this. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .build();

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z0-9-]{1,32}");

    private JsonSupport() {
    }

    /**
     * Writes a map, list or record as JSON text, keeping insertion order.
     *
     * @param value the value
     * @return JSON text
     */
    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * The contract error body: exactly {@code status}, {@code error}, {@code message}, in this order.
     *
     * @param status  HTTP status
     * @param code    error code
     * @param message free text
     * @return JSON text
     */
    public static String error(int status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("error", code);
        body.put("message", message);
        return write(body);
    }

    /** True when the text matches the id pattern {@code [A-Za-z0-9-]{1,32}} completely. */
    public static boolean isIdentifier(String text) {
        return text != null && IDENTIFIER.matcher(text).matches();
    }

    /**
     * Requires {@code application/json}; a charset parameter is allowed only if it is UTF-8.
     *
     * @param contentType the raw Content-Type header, may be null
     * @throws ApiException 415 unsupported_media_type
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw Errors.unsupportedMediaType();
        }
        String[] parts = contentType.split(";", -1);
        if (!"application/json".equalsIgnoreCase(parts[0].strip())) {
            throw Errors.unsupportedMediaType();
        }
        for (int i = 1; i < parts.length; i++) {
            String parameter = parts[i].strip();
            int equals = parameter.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String name = parameter.substring(0, equals).strip().toLowerCase(Locale.ROOT);
            if ("charset".equals(name)) {
                String value = parameter.substring(equals + 1).strip();
                if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                if (!"utf-8".equalsIgnoreCase(value)) {
                    throw Errors.unsupportedMediaType();
                }
            }
        }
    }

    /**
     * Reads the body, at most {@link #MAX_BODY_BYTES}.
     *
     * @param in the request stream
     * @return the bytes
     * @throws IOException  when the stream fails
     * @throws ApiException 400 invalid_request when the body is larger than the limit
     */
    public static byte[] readLimited(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(MAX_BODY_BYTES + 1);
        if (bytes.length > MAX_BODY_BYTES) {
            throw Errors.invalidRequest();
        }
        return bytes;
    }

    /**
     * Parses a body into a JSON object tree, strictly.
     *
     * @param bytes the raw body
     * @return the root object
     * @throws ApiException 400 invalid_request: invalid UTF-8, empty, malformed, duplicate property, trailing token, or a
     *                      root that is not an object (parser messages are never returned: they may quote the body)
     */
    public static JsonNode parseObject(byte[] bytes) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw Errors.invalidRequest();
        }
        if (text.isBlank()) {
            throw Errors.invalidRequest();
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(text);
        } catch (JacksonException e) {
            throw Errors.invalidRequest();
        }
        if (root == null || !root.isObject()) {
            throw Errors.invalidRequest();
        }
        return root;
    }

    /**
     * Rejects an object that has a property outside the allowed set.
     *
     * @param node    an object node
     * @param allowed the known property names
     * @throws ApiException 400 invalid_request
     */
    public static void requireOnly(JsonNode node, Set<String> allowed) {
        for (String name : node.propertyNames()) {
            if (!allowed.contains(name)) {
                throw Errors.invalidRequest();
            }
        }
    }

    /**
     * A required string property.
     *
     * @param node  an object node
     * @param field the property name
     * @return the text
     * @throws ApiException 400 invalid_request when missing or not a string
     */
    public static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            throw Errors.invalidRequest();
        }
        return value.stringValue();
    }

    /**
     * A required integral property that fits an int.
     *
     * @param node  an object node
     * @param field the property name
     * @return the value
     * @throws ApiException 400 invalid_request when missing, not integral, or out of int range
     */
    public static int requiredInt(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
            throw Errors.invalidRequest();
        }
        return value.intValue();
    }
}
