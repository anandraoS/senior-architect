package com.senior.pocketbank.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads and strictly parses the POST body (architectural role: web-layer helper). The body is read and parsed here, not
 * by Spring's message converter, so the strictness is ours: a wrong media type is 415; malformed JSON, trailing tokens,
 * duplicate properties, unknown properties, a missing field, a wrongly typed value, or an {@code amountMinor} that is not
 * an integer fitting a long are all 400 {@code invalid_request}; an empty body is 400 too. Parser messages are never
 * returned (they may quote the body).
 *
 * <p>Order inside one request (see {@link TransferController}): media type, then JSON shape, then the header.
 */
@Component
public class StrictBodyReader {

    /** Largest accepted body: a transfer request is tiny, anything bigger is not one. */
    public static final int MAX_BODY_BYTES = 16 * 1024;

    private static final Set<String> TRANSFER_FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private final JsonMapper mapper;

    /**
     * Creates the reader.
     *
     * @param mapper the single strict web-layer mapper
     */
    public StrictBodyReader(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Checks the media type, reads the body and parses a transfer request.
     *
     * @param request the HTTP request
     * @return the parsed request
     * @throws IOException when the body cannot be read from the connection
     */
    public TransferRequest readTransferRequest(HttpServletRequest request) throws IOException {
        requireJsonContentType(request.getContentType());
        byte[] bytes;
        try (InputStream in = request.getInputStream()) {
            bytes = readBytes(in);
        }
        return parseTransferRequest(bytes);
    }

    /**
     * The Content-Type must be {@code application/json}; a charset parameter is allowed but only UTF-8 (415 otherwise).
     *
     * @param contentType the raw header value, may be null
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw ApiException.unsupportedMediaType();
        }
        boolean acceptable;
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            acceptable = MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)
                    && (type.getCharset() == null || StandardCharsets.UTF_8.equals(type.getCharset()));
        } catch (IllegalArgumentException e) {
            // InvalidMediaTypeException, an unknown or illegal charset name: all of them are an unsupported media type
            acceptable = false;
        }
        if (!acceptable) {
            throw ApiException.unsupportedMediaType();
        }
    }

    /**
     * Reads at most {@link #MAX_BODY_BYTES} (one more byte is read to detect an oversized body).
     *
     * @param in the request body stream
     * @return the bytes
     * @throws IOException when reading fails
     */
    public static byte[] readBytes(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(MAX_BODY_BYTES + 1);
        if (bytes.length > MAX_BODY_BYTES) {
            throw ApiException.invalidRequest("the request body is too large");
        }
        return bytes;
    }

    /**
     * Parses a transfer request body: a JSON object with exactly the three known properties.
     *
     * @param bytes the raw body
     * @return the request
     */
    public TransferRequest parseTransferRequest(byte[] bytes) {
        JsonNode root = readObject(bytes, TRANSFER_FIELDS);
        return new TransferRequest(
                requiredString(root, "fromAccount"),
                requiredString(root, "toAccount"),
                requiredInteger(root, "amountMinor"));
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
            throw ApiException.invalidRequest("the request body is not valid UTF-8 JSON");
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            // duplicate property, trailing token, syntax error: the parser's text is not returned
            throw ApiException.invalidRequest("the request body is not valid JSON");
        }
        if (root == null || root.isMissingNode()) {
            throw ApiException.invalidRequest("the request body is empty");
        }
        if (!root.isObject()) {
            throw ApiException.invalidRequest("the request body must be a JSON object");
        }
        for (String name : root.propertyNames()) {
            if (!allowed.contains(name)) {
                throw ApiException.invalidRequest("the request body contains an unknown property");
            }
        }
        return root;
    }

    /** A required property that must be a JSON string. */
    static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw ApiException.invalidRequest(field + " is required and must be a string");
        }
        return node.stringValue();
    }

    /** A required property that must be a JSON integer that fits a long (a string, a fraction, an exponent is invalid). */
    static long requiredInteger(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isIntegralNumber() || !node.canConvertToLong()) {
            throw ApiException.invalidRequest(field + " is required and must be an integer that fits a long");
        }
        return node.longValue();
    }
}
