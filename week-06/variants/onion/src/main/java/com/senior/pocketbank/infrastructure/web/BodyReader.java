package com.senior.pocketbank.infrastructure.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;

import com.senior.pocketbank.application.InvalidInputException;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): reads and strictly parses POST bodies. The body is read and parsed here, not by Spring's
 * message converter, so the strictness does not depend on a framework default: malformed JSON, trailing tokens, duplicate
 * properties, unknown properties, missing properties and values of the wrong JSON type are all {@code invalid_request},
 * and a number can never be coerced into a string. Parser messages are never returned (they may quote the body).
 */
public final class BodyReader {

    /** Largest accepted body: a transfer request is far smaller. */
    static final int MAX_BODY_BYTES = 4096;

    private final JsonMapper mapper;

    /**
     * Creates the reader.
     *
     * @param mapper the single strict web-layer mapper
     */
    public BodyReader(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Content-Type must be application/json; a charset parameter is allowed but only UTF-8 (415 otherwise).
     *
     * @param request the request
     */
    public void requireJson(HttpServletRequest request) {
        checkContentType(request.getContentType());
    }

    /**
     * The content type rule on its own (testable without a servlet request).
     *
     * @param contentType the raw Content-Type header value, may be null
     * @throws ApiException 415 when it is not application/json in UTF-8
     */
    static void checkContentType(String contentType) {
        if (contentType == null) {
            throw new ApiException(ApiError.unsupportedMediaType());
        }
        MediaType type;
        try {
            type = MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            throw new ApiException(ApiError.unsupportedMediaType());
        }
        if (!MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)) {
            throw new ApiException(ApiError.unsupportedMediaType());
        }
        if (type.getCharset() != null && !StandardCharsets.UTF_8.equals(type.getCharset())) {
            throw new ApiException(ApiError.unsupportedMediaType());
        }
    }

    /**
     * Reads the request body (at most {@link #MAX_BODY_BYTES}).
     *
     * @param request the request
     * @return the raw bytes
     * @throws IOException when the stream fails
     */
    public byte[] readBytes(HttpServletRequest request) throws IOException {
        byte[] bytes;
        try (InputStream in = request.getInputStream()) {
            bytes = in.readNBytes(MAX_BODY_BYTES + 1);
        }
        if (bytes.length > MAX_BODY_BYTES) {
            throw InvalidInputException.invalidRequest();
        }
        return bytes;
    }

    /**
     * Parses a body that must be a JSON object whose property names are all in {@code allowed}.
     *
     * @param bytes   the raw body
     * @param allowed the known property names
     * @return the object node
     * @throws InvalidInputException for every shape problem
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
            throw InvalidInputException.invalidRequest();
        }
        if (text.isBlank()) {
            throw InvalidInputException.invalidRequest(); // an empty body
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw InvalidInputException.invalidRequest();
        }
        if (root == null || !root.isObject()) {
            throw InvalidInputException.invalidRequest();
        }
        for (String name : root.propertyNames()) {
            if (!allowed.contains(name)) {
                throw InvalidInputException.invalidRequest();
            }
        }
        return root;
    }

    /**
     * A required property that must be a JSON string.
     *
     * @param root  the object
     * @param field the property name
     * @return the string value
     */
    public static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw InvalidInputException.invalidRequest();
        }
        return node.stringValue();
    }

    /**
     * A required property that must be a JSON integer that fits a long (a string, a fraction, an exponent form and a value
     * beyond the long range are all invalid).
     *
     * @param root  the object
     * @param field the property name
     * @return the value
     */
    public static long requiredInteger(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToLong()) {
            throw InvalidInputException.invalidRequest();
        }
        return node.longValue();
    }
}
