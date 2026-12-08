package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;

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
 * Driving-adapter helper: checks the media type and reads the POST /transfers body strictly into the input port's command.
 * It has no Spring dependency, so a plain test can cover every malformed shape. The body is read here, not by Spring's
 * message converter, so the strictness never depends on a framework default. A decoding error, a syntax error (also
 * duplicate names and trailing tokens), an unknown or missing property, or a value of the wrong JSON type is a 400
 * {@code invalid_request}; the idempotency key is NOT judged here (the use case does that, after the body).
 */
public final class TransferRequestParser {

    private static final Set<String> FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private final JsonMapper mapper;

    /**
     * Creates the parser.
     *
     * @param mapper the strict web mapper
     */
    public TransferRequestParser(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Requires {@code application/json}; a charset parameter is allowed but only UTF-8.
     *
     * @param contentType the Content-Type header value, may be null
     * @throws ApiException 415 unsupported_media_type
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null) {
            throw ApiException.unsupportedMediaType();
        }
        String[] parts = contentType.split(";");
        if (!"application/json".equals(parts[0].trim().toLowerCase(Locale.ROOT))) {
            throw ApiException.unsupportedMediaType();
        }
        for (int i = 1; i < parts.length; i++) {
            String parameter = parts[i].trim();
            int equals = parameter.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String name = parameter.substring(0, equals).trim().toLowerCase(Locale.ROOT);
            if ("charset".equals(name)) {
                String value = parameter.substring(equals + 1).trim().toLowerCase(Locale.ROOT);
                if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                if (!"utf-8".equals(value)) {
                    throw ApiException.unsupportedMediaType();
                }
            }
        }
    }

    /**
     * Parses the body into a command.
     *
     * @param body           the raw request body
     * @param idempotencyKey the Idempotency-Key header value, null when missing (passed through unjudged)
     * @return the command
     * @throws ApiException 400 invalid_request
     */
    public TransferMoneyUseCase.Command parse(byte[] body, String idempotencyKey) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body))
                    .toString();
        } catch (CharacterCodingException e) {
            throw ApiException.invalidRequest("the request body is not valid UTF-8");
        }
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            // the parser message may quote the body: it is neither returned nor logged
            throw ApiException.invalidRequest("the request body is not valid JSON");
        }
        if (root == null || root.isMissingNode() || !root.isObject()) {
            throw ApiException.invalidRequest("the request body must be a JSON object");
        }
        for (String name : root.propertyNames()) {
            if (!FIELDS.contains(name)) {
                throw ApiException.invalidRequest("the request body contains an unknown property");
            }
        }
        String from = requiredString(root, "fromAccount");
        String to = requiredString(root, "toAccount");
        JsonNode amount = root.get("amountMinor");
        if (amount == null || !amount.isIntegralNumber() || !amount.canConvertToLong()) {
            throw ApiException.invalidRequest("amountMinor is required and must be an integer that fits a long");
        }
        return new TransferMoneyUseCase.Command(idempotencyKey, from, to, amount.longValue());
    }

    private static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw ApiException.invalidRequest(field + " is required and must be a string");
        }
        return node.stringValue();
    }
}
