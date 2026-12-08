package com.senior.pocketbank.adapter.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): reads and judges the SHAPE of a transfer request, with no servlet and no Spring type, so every
 * rule can be tested with plain JUnit. The body is read and parsed here, not by Spring's message converter, so the
 * strictness does not depend on a framework default.
 *
 * <p>Shape means: media type JSON in UTF-8; valid UTF-8; syntactically valid JSON without duplicate names or trailing
 * tokens; an object with exactly the three known properties; strings for the accounts; for {@code amountMinor} an INTEGRAL
 * number that fits a long (a fraction, an exponent, a string or a huge value is rejected). The VALUES (key format, range,
 * existence) are the use case's business. Parser messages are never returned (they may quote the body).
 */
public final class RequestBodies {

    /** Largest accepted body; a transfer request is under 200 bytes. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    private static final Set<String> TRANSFER_FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private RequestBodies() {
    }

    /**
     * The shape-checked fields of a transfer request.
     *
     * @param fromAccount source id as sent
     * @param toAccount   destination id as sent
     * @param amountMinor amount as sent
     */
    public record TransferBody(String fromAccount, String toAccount, long amountMinor) {
    }

    /**
     * Requires {@code application/json}; a charset parameter is allowed only if it is UTF-8.
     *
     * @param contentType the raw Content-Type header, may be null
     * @throws ApiException 415 unsupported_media_type
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw ApiErrors.unsupportedMediaType();
        }
        String[] parts = contentType.split(";", -1);
        if (!"application/json".equalsIgnoreCase(parts[0].strip())) {
            throw ApiErrors.unsupportedMediaType();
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
                    throw ApiErrors.unsupportedMediaType();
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
            throw ApiErrors.invalidRequest();
        }
        return bytes;
    }

    /**
     * Parses and shape-checks a transfer request body.
     *
     * @param mapper the strict web-layer mapper
     * @param bytes  the raw body
     * @return the three fields
     * @throws ApiException 400 invalid_request for every shape violation
     */
    public static TransferBody parseTransfer(JsonMapper mapper, byte[] bytes) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw ApiErrors.invalidRequest();
        }
        if (text.isBlank()) {
            throw ApiErrors.invalidRequest(); // an empty body
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw ApiErrors.invalidRequest();
        }
        if (root == null || !root.isObject()) {
            throw ApiErrors.invalidRequest();
        }
        for (String name : root.propertyNames()) {
            if (!TRANSFER_FIELDS.contains(name)) {
                throw ApiErrors.invalidRequest();
            }
        }
        return new TransferBody(requiredString(root, "fromAccount"), requiredString(root, "toAccount"),
                requiredInteger(root, "amountMinor"));
    }

    private static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw ApiErrors.invalidRequest();
        }
        return node.stringValue();
    }

    private static long requiredInteger(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToLong()) {
            throw ApiErrors.invalidRequest();
        }
        return node.longValue();
    }
}
