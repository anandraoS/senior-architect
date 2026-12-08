package com.senior.payplay.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads and strictly parses POST bodies for the controllers. The body is read and parsed here, not by Spring's message
 * converter, so the strictness does not depend on a framework default: duplicate keys and trailing tokens are syntax errors
 * ({@code malformed_json}); unknown properties, missing properties and values of the wrong JSON type are
 * {@code invalid_request}, so a number can never be coerced into a string or the other way round. Syntax messages from the
 * parser are never returned or logged (they may quote the body, and the body may hold an instrument).
 */
@Component
public class BodyReader {

    private final JsonMapper mapper;

    /**
     * Creates the reader.
     *
     * @param mapper the single strict web-layer mapper
     */
    public BodyReader(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** Content-Type must be application/json; a charset parameter is allowed but only UTF-8 (415 otherwise). */
    public void requireJson(HttpServletRequest request) {
        String contentType = request.getContentType();
        if (contentType == null) {
            throw ApiErrors.unsupportedMediaType();
        }
        MediaType type;
        try {
            type = MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            throw ApiErrors.unsupportedMediaType();
        }
        if (!MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)) {
            throw ApiErrors.unsupportedMediaType();
        }
        if (type.getCharset() != null && !StandardCharsets.UTF_8.equals(type.getCharset())) {
            throw ApiErrors.unsupportedMediaType();
        }
    }

    /** Reads at most the limit (+1 byte to detect a lying Content-Length); 413 above it. */
    public byte[] readBytes(HttpServletRequest request) throws IOException {
        byte[] bytes;
        try (InputStream in = request.getInputStream()) {
            bytes = in.readNBytes(Limits.MAX_BODY_BYTES + 1);
        }
        if (bytes.length > Limits.MAX_BODY_BYTES) {
            throw ApiErrors.payloadTooLarge();
        }
        return bytes;
    }

    /**
     * Parses a body that must be a JSON object whose property names are all in {@code allowed}.
     *
     * @param bytes   the raw body
     * @param allowed the known property names
     * @return the object node
     */
    public JsonNode readObject(byte[] bytes, Set<String> allowed) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw ApiErrors.malformedJson();
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw ApiErrors.malformedJson();
        }
        if (root == null || root.isMissingNode()) {
            throw ApiErrors.malformedJson(); // an empty body
        }
        if (!root.isObject()) {
            throw ApiErrors.invalidRequest("the request body must be a JSON object");
        }
        for (String name : root.propertyNames()) {
            if (!allowed.contains(name)) {
                throw ApiErrors.invalidRequest("the request body contains an unknown property");
            }
        }
        return root;
    }

    /** A required property that must be a JSON string. */
    public static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw ApiErrors.invalidRequest(field + " is required and must be a string");
        }
        return node.stringValue();
    }

    /** A property that may be absent or null, otherwise must be a JSON string. */
    public static String optionalString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        if (!node.isString()) {
            throw ApiErrors.invalidRequest(field + " must be a string");
        }
        return node.stringValue();
    }

    /** A required property that must be a JSON integer that fits a long (a string or a fraction is invalid). */
    public static long requiredInteger(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToLong()) {
            throw ApiErrors.invalidRequest(field + " is required and must be an integer");
        }
        return node.longValue();
    }
}
