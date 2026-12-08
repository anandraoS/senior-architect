package com.senior.coinledger.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.web.HttpMediaTypeNotSupportedException;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Web layer: the ONE strict JSON helper of the event-sourced app.
 * <ul>
 *   <li>Writing: records and {@link LinkedHashMap} keep declaration or insertion order (Jackson 3 sorts properties
 *       alphabetically by default, which is switched off), so response fields keep the contract order. Controllers answer with
 *       {@code ResponseEntity<String>} built from {@link #write}.</li>
 *   <li>Reading: the body is parsed into a tree by a strict mapper (duplicate property names and trailing tokens are errors)
 *       and every type is checked from the tree, never by Spring's message converter. Every shape violation is an
 *       {@link ApiException} 400 {@code invalid_request}; parser messages are never returned to the client.</li>
 *   <li>The one owner of the message text of the generic error codes: the same code carries the same text everywhere.</li>
 * </ul>
 */
public final class ApiJson {

    /** Largest accepted request body in bytes; at most this plus one byte is ever read. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    /** The error code for every request-shape problem. */
    public static final String INVALID_REQUEST = "invalid_request";

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .build();

    private ApiJson() {
    }

    /**
     * Writes a value as JSON text, properties in declaration or insertion order.
     *
     * @param value a record, a map, a list, a tree node or a scalar
     * @return the JSON text
     */
    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * Reads the whole request body, never more than {@link #MAX_BODY_BYTES} plus one byte.
     *
     * @param in the request stream
     * @return the bytes (possibly one more than the limit: {@link #parseObject(byte[])} refuses that)
     * @throws IOException when the stream cannot be read
     */
    public static byte[] readBody(InputStream in) throws IOException {
        return in.readNBytes(MAX_BODY_BYTES + 1);
    }

    /**
     * Parses a request body that must be exactly one JSON object.
     *
     * @param body the body text
     * @return the root object node
     * @throws ApiException 400 {@code invalid_request} for an empty body, malformed JSON, a duplicate property, trailing
     *                      tokens or a root that is not an object
     */
    public static JsonNode parseObject(String body) {
        if (body == null || body.isBlank()) {
            throw invalid("the request body must be a JSON object");
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(body);
        } catch (JacksonException e) {
            throw invalid("the request body is not valid JSON");
        }
        if (root == null || !root.isObject()) {
            throw invalid("the request body must be a JSON object");
        }
        return root;
    }

    /**
     * Parses raw request bytes: at most {@link #MAX_BODY_BYTES}, strict UTF-8 decoding, then {@link #parseObject(String)}.
     *
     * @param body the raw body
     * @return the root object node
     * @throws ApiException 400 {@code invalid_request} as above, also for malformed UTF-8, an empty or an oversize body
     */
    public static JsonNode parseObject(byte[] body) {
        if (body == null || body.length == 0 || body.length > MAX_BODY_BYTES) {
            throw invalid("the request body must be a JSON object of reasonable size");
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body))
                    .toString();
        } catch (CharacterCodingException e) {
            throw invalid("the request body is not valid UTF-8");
        }
        return parseObject(text);
    }

    /**
     * Requires a string property.
     *
     * @param node  the object node
     * @param field the property name
     * @return the text
     * @throws ApiException 400 {@code invalid_request} when the property is missing or not a JSON string
     */
    public static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            throw invalid("property '" + field + "' must be a string");
        }
        return value.stringValue();
    }

    /**
     * Reads an optional string property.
     *
     * @param node  the object node
     * @param field the property name
     * @return the text, or null when the property is absent
     * @throws ApiException 400 {@code invalid_request} when the property is present but not a JSON string (null included)
     */
    public static String optionalText(JsonNode node, String field) {
        if (!node.has(field)) {
            return null;
        }
        return requiredText(node, field);
    }

    /**
     * Requires an integral number that fits a {@code long} (a string, a fraction, an exponent or a huge value is refused).
     *
     * @param node  the object node
     * @param field the property name
     * @return the value
     * @throws ApiException 400 {@code invalid_request} otherwise
     */
    public static long requiredLong(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()) {
            throw invalid("property '" + field + "' must be an integer");
        }
        return value.longValue();
    }

    /**
     * Reads an optional integral property that must be at least zero and fit an {@code int}.
     *
     * @param node  the object node
     * @param field the property name
     * @return the value, or null when the property is absent
     * @throws ApiException 400 {@code invalid_request} when present but not such a number (null included)
     */
    public static Integer optionalNonNegativeInt(JsonNode node, String field) {
        if (!node.has(field)) {
            return null;
        }
        JsonNode value = node.get(field);
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 0) {
            throw invalid("property '" + field + "' must be an integer of at least 0");
        }
        return value.intValue();
    }

    /**
     * Refuses unknown properties.
     *
     * @param node    the object node
     * @param allowed the only property names that may appear
     * @throws ApiException 400 {@code invalid_request} for the first property not in the set
     */
    public static void requireOnlyFields(JsonNode node, Set<String> allowed) {
        for (String name : node.propertyNames()) {
            if (!allowed.contains(name)) {
                throw invalid("unknown property '" + name + "'");
            }
        }
    }

    /**
     * Builds the contract error body {@code {"status":..,"error":"..","message":".."}} (these three fields, this order).
     *
     * @param status  the HTTP status repeated in the body
     * @param code    the stable error code
     * @param message the human readable message; a null message is replaced by the standard text of the code
     * @return the JSON text
     */
    public static String error(int status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("error", code);
        body.put("message", message == null ? standardMessage(code) : message);
        return write(body);
    }

    /**
     * The one place that owns the message text of the error codes.
     *
     * @param code an error code
     * @return its standard message, or a neutral text for a code without one
     */
    public static String standardMessage(String code) {
        return switch (code) {
            case "not_found" -> "no such resource";
            case "method_not_allowed" -> "the method is not allowed for this resource";
            case "unsupported_media_type" -> "the request body must be application/json in UTF-8";
            case INVALID_REQUEST -> "the request is not valid";
            case "internal_error" -> "the server could not process the request";
            case "forbidden_host" -> "the Host header must be 127.0.0.1:<port> or localhost:<port>";
            case "lab_header_required" -> "POST to /lab needs the header X-CoinLedger-Lab: 1";
            case "member_not_found" -> "the member has no events";
            case "invalid_points" -> "points must be an integer between 1 and 1000000";
            case "insufficient_points" -> "the member has fewer points than the redemption asks for";
            case "command_conflict" -> "the command id was already used for a different command";
            case "version_not_found" -> "the member has no such version";
            case "event_not_found" -> "no such event";
            case "snapshot_not_found" -> "the member has no snapshot";
            default -> "the request failed";
        };
    }

    /**
     * The message of a {@code version_conflict}: it names the version the stream is really at.
     *
     * @param currentVersion the current version of the member's stream
     * @return the message text
     */
    public static String versionConflictMessage(int currentVersion) {
        return "the expected version does not match; the member is at version " + currentVersion;
    }

    /**
     * Judges a {@code Content-Type} header: {@code application/json}, and a charset parameter only if it is UTF-8.
     *
     * @param contentType the raw header, may be null
     * @return true when acceptable
     */
    public static boolean isJsonUtf8(String contentType) {
        if (contentType == null) {
            return false;
        }
        String[] parts = contentType.split(";", -1);
        if (!"application/json".equalsIgnoreCase(parts[0].strip())) {
            return false;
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
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Requires a JSON UTF-8 {@code Content-Type}. The check is done by hand because Spring's {@code consumes} matching ignores
     * the charset parameter.
     *
     * @param contentType the raw header, may be null
     * @throws HttpMediaTypeNotSupportedException answered as 415 {@code unsupported_media_type} by the exception handler
     */
    public static void requireJsonUtf8(String contentType) throws HttpMediaTypeNotSupportedException {
        if (!isJsonUtf8(contentType)) {
            throw new HttpMediaTypeNotSupportedException((MediaType) null, List.of(MediaType.APPLICATION_JSON));
        }
    }

    /**
     * Creates the 400 failure of this class.
     *
     * @param message the message (never a parser message or a value that could be a secret)
     * @return the exception, to be thrown by the caller
     */
    public static ApiException invalid(String message) {
        return new ApiException(400, INVALID_REQUEST, message);
    }
}
