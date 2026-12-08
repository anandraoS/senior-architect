package com.senior.fulfilment.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.senior.fulfilment.domain.Shipment;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * API layer: reads and judges the SHAPE of a shipment request, with no servlet and no Spring type, so every rule can be
 * tested with plain JUnit. The body is read and parsed here, not by Spring's message converter, so the strictness does not
 * depend on a framework default. This is the service's OWN copy of the strict reader (no code shared with the monolith).
 *
 * <p>Shape means: media type JSON in UTF-8; valid UTF-8; syntactically valid JSON without duplicate names or trailing
 * tokens; an object with exactly the properties {@code orderId} and {@code lines}; {@code orderId} a string; {@code lines}
 * an array of objects with exactly {@code productId} (a string) and {@code quantity} (an INTEGRAL number that fits an int:
 * a fraction, an exponent, a string or a huge value is rejected). The VALUES (id formats, line count, quantity range) are
 * the domain's business ({@code ShipmentRules}). Parser messages are never returned (they may quote the body).
 */
public final class StrictBodyReader {

    /** Largest accepted body; a shipment request is under 1 KB. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    private static final Set<String> BODY_FIELDS = Set.of("orderId", "lines");
    private static final Set<String> LINE_FIELDS = Set.of("productId", "quantity");

    private StrictBodyReader() {
    }

    /**
     * The shape-checked content of a shipment request.
     *
     * @param orderId the order id as sent
     * @param lines   the lines as sent, in order
     */
    public record ShipmentBody(String orderId, List<Shipment.Line> lines) {
    }

    /**
     * Requires {@code application/json}; a charset parameter is allowed only if it is UTF-8.
     *
     * @param contentType the raw Content-Type header, may be null
     * @throws ApiException 415 unsupported_media_type
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw new ApiException(ApiErrors.UNSUPPORTED_MEDIA_TYPE);
        }
        String[] parts = contentType.split(";", -1);
        if (!"application/json".equalsIgnoreCase(parts[0].strip())) {
            throw new ApiException(ApiErrors.UNSUPPORTED_MEDIA_TYPE);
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
                    throw new ApiException(ApiErrors.UNSUPPORTED_MEDIA_TYPE);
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
            throw new ApiException(ApiErrors.INVALID_REQUEST);
        }
        return bytes;
    }

    /**
     * Parses and shape-checks a shipment request body.
     *
     * @param mapper the strict mapper ({@link ApiJson#newMapper()})
     * @param bytes  the raw body
     * @return the order id and the lines
     * @throws ApiException 400 invalid_request for every shape violation
     */
    public static ShipmentBody parseShipment(JsonMapper mapper, byte[] bytes) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw invalid();
        }
        if (text.isBlank()) {
            throw invalid(); // an empty body
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw invalid();
        }
        if (root == null || !root.isObject()) {
            throw invalid();
        }
        requireOnly(root, BODY_FIELDS);
        String orderId = requiredString(root, "orderId");
        JsonNode linesNode = root.get("lines");
        if (linesNode == null || !linesNode.isArray()) {
            throw invalid();
        }
        List<Shipment.Line> lines = new ArrayList<>();
        for (int i = 0; i < linesNode.size(); i++) {
            JsonNode lineNode = linesNode.get(i);
            if (lineNode == null || !lineNode.isObject()) {
                throw invalid();
            }
            requireOnly(lineNode, LINE_FIELDS);
            lines.add(new Shipment.Line(requiredString(lineNode, "productId"), requiredInt(lineNode, "quantity")));
        }
        return new ShipmentBody(orderId, lines);
    }

    private static void requireOnly(JsonNode object, Set<String> allowed) {
        for (String name : object.propertyNames()) {
            if (!allowed.contains(name)) {
                throw invalid(); // an unknown property
            }
        }
    }

    private static String requiredString(JsonNode object, String field) {
        JsonNode node = object.get(field);
        if (node == null || !node.isString()) {
            throw invalid();
        }
        return node.stringValue();
    }

    private static int requiredInt(JsonNode object, String field) {
        JsonNode node = object.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToInt()) {
            throw invalid();
        }
        return node.intValue();
    }

    private static ApiException invalid() {
        return new ApiException(ApiErrors.INVALID_REQUEST);
    }
}
