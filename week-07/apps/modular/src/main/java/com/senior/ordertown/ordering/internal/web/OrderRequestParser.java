package com.senior.ordertown.ordering.internal.web;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import com.senior.ordertown.ordering.PlaceOrderCommand;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.StockLine;
import com.senior.ordertown.shared.web.ApiJson;

import tools.jackson.databind.JsonNode;

/**
 * Module internal (ordering web): strict reading of the {@code POST /api/v1/orders} request, as plain static methods
 * (no Spring types, so it is unit-tested without a context).
 *
 * <p>Check order: the media type is judged by the controller first ({@code ApiJson.requireJsonUtf8}); then the body is
 * read with a size limit ({@link #readBody}), decoded as strict UTF-8 and parsed by {@code ApiJson.parseObject}
 * (empty body, malformed JSON, trailing tokens, duplicate properties, non-object root); then the shape is checked
 * here: exactly the properties {@code customerId} and {@code lines}, each line exactly {@code productId} and
 * {@code quantity}, ids matching the id pattern, quantity an integral number that fits an int. Every violation is
 * 400 {@code invalid_request}. The business rules ({@code invalid_lines}, {@code invalid_quantity}) are NOT judged
 * here: they belong to {@code OrderService}, so the contract's check order is kept.
 */
final class OrderRequestParser {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9-]{1,32}");
    private static final Set<String> ORDER_FIELDS = Set.of("customerId", "lines");
    private static final Set<String> LINE_FIELDS = Set.of("productId", "quantity");

    private OrderRequestParser() {
    }

    /**
     * Reads the whole body, refusing more than {@link ApiJson#MAX_BODY_BYTES}.
     *
     * @param in the request stream
     * @return the bytes
     * @throws IOException     when the stream cannot be read
     * @throws DomainException 400 {@code invalid_request} when the body is too large
     */
    static byte[] readBody(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(ApiJson.MAX_BODY_BYTES + 1);
        if (bytes.length > ApiJson.MAX_BODY_BYTES) {
            throw invalidRequest("request body is too large");
        }
        return bytes;
    }

    /**
     * Parses and shape-checks an order request given as bytes (strict UTF-8, size limit and emptiness are checked by
     * {@code ApiJson}).
     *
     * @param body the raw body
     * @return the command (lines possibly empty or too many: the service judges that)
     * @throws DomainException 400 {@code invalid_request} for any violation
     */
    static PlaceOrderCommand parse(byte[] body) {
        return shape(ApiJson.parseObject(body));
    }

    /**
     * Parses and shape-checks an order request given as text.
     *
     * @param body the decoded body
     * @return the command
     * @throws DomainException 400 {@code invalid_request} for any violation
     */
    static PlaceOrderCommand parse(String body) {
        return shape(ApiJson.parseObject(body));
    }

    private static PlaceOrderCommand shape(JsonNode root) {
        ApiJson.requireOnlyFields(root, ORDER_FIELDS);
        String customerId = id(ApiJson.requiredText(root, "customerId"), "customerId");
        JsonNode lines = ApiJson.requiredArray(root, "lines");
        List<StockLine> parsed = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            JsonNode line = lines.get(i);
            if (!line.isObject()) {
                throw invalidRequest("every line must be an object");
            }
            ApiJson.requireOnlyFields(line, LINE_FIELDS);
            String productId = id(ApiJson.requiredText(line, "productId"), "productId");
            int quantity = ApiJson.requiredInt(line, "quantity");
            parsed.add(new StockLine(productId, quantity));
        }
        return new PlaceOrderCommand(customerId, List.copyOf(parsed));
    }

    private static String id(String value, String field) {
        if (!ID.matcher(value).matches()) {
            throw invalidRequest(field + " does not match the id pattern");
        }
        return value;
    }

    private static DomainException invalidRequest(String message) {
        return new DomainException(ErrorKind.INVALID, ApiJson.INVALID_REQUEST, message);
    }
}
