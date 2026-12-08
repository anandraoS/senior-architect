package com.senior.coinledger.crud.web;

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

import com.senior.coinledger.crud.LedgerException;
import com.senior.coinledger.crud.LedgerService;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Role: the ONE strict JSON helper of the CRUD baseline (reading and writing), free of any Spring type so it is tested with
 * plain JUnit.
 * <ul>
 *   <li>Writing: {@link LinkedHashMap} keeps insertion order (Jackson 3 sorts alphabetically by default, which is switched
 *       off). Controllers answer with {@code ResponseEntity<String>} built from {@link #write}.</li>
 *   <li>Reading: the body is parsed into a tree by a strict mapper (duplicate names and trailing tokens are errors) and
 *       every type is checked from the tree, never by Spring's message converter. Every shape violation is a
 *       {@link LedgerException} 400 {@code invalid_request}; parser messages (which may quote the body) are never returned.</li>
 * </ul>
 */
public final class ApiJson {

    /** Largest accepted request body in bytes. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    /** The error code of every request-shape problem. */
    public static final String INVALID_REQUEST = "invalid_request";

    private static final Set<String> COMMAND_FIELDS = Set.of("commandId", "points", "reason", "expectedVersion");

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .build();

    private ApiJson() {
    }

    /**
     * The shape-checked content of an earn or redeem request.
     *
     * @param commandId       the command id (matches its pattern)
     * @param points          the points as sent (the range is the service's business)
     * @param reason          the reason (matches its pattern) or null when absent
     * @param expectedVersion the expected version (&gt;= 0) or null when absent
     */
    public record CommandBody(String commandId, long points, String reason, Integer expectedVersion) {
    }

    /**
     * Writes a value as JSON text, properties in insertion order.
     *
     * @param value a map, a list or a scalar
     * @return the JSON text
     */
    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * Builds the contract error body {@code {"status":..,"error":"..","message":".."}} (these three fields, this order).
     *
     * @param status  the HTTP status repeated in the body
     * @param code    the stable error code
     * @param message the message; a null message is replaced by the standard text of the code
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
     * The one place that owns the message text of the generic error codes.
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
            default -> "the request failed";
        };
    }

    /**
     * Parses a request body that must be exactly one JSON object.
     *
     * @param body the body text
     * @return the root object node
     * @throws LedgerException 400 {@code invalid_request} for an empty body, malformed JSON, a duplicate property, trailing
     *                         tokens or a root that is not an object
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
     * Parses raw request bytes: at most {@link #MAX_BODY_BYTES}, strict UTF-8, then {@link #parseObject(String)}.
     *
     * @param body the raw body
     * @return the root object node
     * @throws LedgerException 400 {@code invalid_request} as above, also for malformed UTF-8 or an oversize body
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
     * Reads a request body from a stream, at most {@link #MAX_BODY_BYTES} plus one byte.
     *
     * @param in the request stream
     * @return the bytes (never more than {@code MAX_BODY_BYTES + 1}; {@link #parseObject(byte[])} refuses the extra byte)
     * @throws IOException when the stream fails
     */
    public static byte[] readLimited(InputStream in) throws IOException {
        return in.readNBytes(MAX_BODY_BYTES + 1);
    }

    /**
     * Parses and shape-checks an earn or redeem body: an object with only the properties {@code commandId} (string,
     * pattern), {@code points} (integral number that fits a long), {@code reason} (optional string, pattern) and
     * {@code expectedVersion} (optional integral number, 0..int range).
     *
     * @param body the raw body
     * @return the checked content
     * @throws LedgerException 400 {@code invalid_request} for every shape violation
     */
    public static CommandBody parseCommand(byte[] body) {
        JsonNode root = parseObject(body);
        for (String name : root.propertyNames()) {
            if (!COMMAND_FIELDS.contains(name)) {
                throw invalid("unknown property");
            }
        }
        String commandId = requiredText(root, "commandId");
        if (!LedgerService.validCommandId(commandId)) {
            throw invalid("property 'commandId' does not match its pattern");
        }
        JsonNode pointsNode = root.get("points");
        if (pointsNode == null || !pointsNode.isIntegralNumber() || !pointsNode.canConvertToLong()) {
            throw invalid("property 'points' must be an integer");
        }
        String reason = null;
        if (root.has("reason")) {
            reason = requiredText(root, "reason");
            if (!LedgerService.validReason(reason)) {
                throw invalid("property 'reason' does not match its pattern");
            }
        }
        Integer expectedVersion = null;
        if (root.has("expectedVersion")) {
            JsonNode versionNode = root.get("expectedVersion");
            if (!versionNode.isIntegralNumber() || !versionNode.canConvertToInt() || versionNode.intValue() < 0) {
                throw invalid("property 'expectedVersion' must be an integer of 0 or more");
            }
            expectedVersion = versionNode.intValue();
        }
        return new CommandBody(commandId, pointsNode.longValue(), reason, expectedVersion);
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
     * Requires a JSON UTF-8 {@code Content-Type} (the first check of every command).
     *
     * @param contentType the raw header, may be null
     * @throws LedgerException 415 {@code unsupported_media_type}
     */
    public static void requireJsonUtf8(String contentType) {
        if (!isJsonUtf8(contentType)) {
            throw LedgerException.unsupportedMediaType();
        }
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            throw invalid("property '" + field + "' must be a string");
        }
        return value.stringValue();
    }

    private static LedgerException invalid(String detail) {
        return LedgerException.invalidRequest(detail);
    }
}
