package com.senior.ordertown.fulfilment.internal.remote;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.FulfilmentUnavailableException;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;
import com.senior.ordertown.shared.StockLine;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Module internal (fulfilment, adapter): the remote implementation of {@link FulfilmentPort}, an HTTP client of the
 * extracted fulfilment service. It is the ONLY class of the whole application that uses {@code java.net.http} (rule MR6),
 * and it is the place where the cost of the extraction becomes visible: latency, timeouts and a failure mode that did not
 * exist in process.
 *
 * <ul>
 *   <li>Request: {@code POST {url}/api/v1/shipments}, {@code Content-Type: application/json}, body
 *       {@code {"orderId":...,"lines":[{"productId":...,"quantity":...}]}}. The service is idempotent per order id, so a
 *       redelivery after a failure cannot create a second shipment.</li>
 *   <li>Timeouts: a connect timeout and a request timeout, both bounded and configured. There is no retry and no circuit
 *       breaker; a retry happens only through the lab redelivery (known limitation).</li>
 *   <li>Tolerant reader: status 200 and 201 are accepted; unknown JSON fields are ignored (the service may add fields in a
 *       backward-compatible evolution); the fields shipmentId, orderId, carrier, trackingCode and status are required.</li>
 *   <li>Every other outcome (I/O error, timeout, interruption, other status, oversized or malformed body, a missing
 *       field, a receipt for another order) becomes a {@link FulfilmentUnavailableException}. Its message names the
 *       general cause only: it never contains a response body, and the class holds no secret (none exists this week).</li>
 * </ul>
 *
 * <p>Known limitation: the request timeout bounds the wait for the response; a server that sends the headers quickly and
 * then dribbles the body is not bounded separately.
 */
public final class HttpFulfilmentPort implements FulfilmentPort {

    /** Path of the shipment-creation endpoint on the service. */
    static final String PATH = "/api/v1/shipments";

    /** Largest accepted response body in characters: a receipt is tiny, anything larger is not one. */
    static final int MAX_BODY_CHARS = 64 * 1024;

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private final HttpClient client;
    private final URI endpoint;
    private final Duration requestTimeout;

    /**
     * Creates the adapter.
     *
     * @param baseUrl          the service root, for example {@code http://127.0.0.1:20703} (validated at startup by the
     *                         platform: loopback only)
     * @param connectTimeoutMs maximum time to establish the connection, in milliseconds (positive)
     * @param readTimeoutMs    maximum time to wait for the response, in milliseconds (positive)
     * @throws IllegalArgumentException when the URL is not a valid URI or a timeout is not positive
     */
    public HttpFulfilmentPort(String baseUrl, int connectTimeoutMs, int readTimeoutMs) {
        Objects.requireNonNull(baseUrl, "baseUrl");
        if (connectTimeoutMs <= 0 || readTimeoutMs <= 0) {
            throw new IllegalArgumentException("timeouts must be positive");
        }
        String root = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.endpoint = URI.create(root + PATH);
        this.requestTimeout = Duration.ofMillis(readTimeoutMs);
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .proxy(HttpClient.Builder.NO_PROXY)
                .build();
    }

    @Override
    public ShipmentReceipt ship(ShipmentRequest request) {
        HttpRequest httpRequest = HttpRequest.newBuilder(endpoint)
                .timeout(requestTimeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(toJson(request), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response;
        try {
            response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new FulfilmentUnavailableException("the fulfilment service did not answer in time", e);
        } catch (IOException e) {
            throw new FulfilmentUnavailableException("the fulfilment service is not reachable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FulfilmentUnavailableException("the call to the fulfilment service was interrupted", e);
        }
        int status = response.statusCode();
        if (status != 200 && status != 201) {
            throw new FulfilmentUnavailableException("the fulfilment service answered status " + status);
        }
        return parse(response.body(), request.orderId());
    }

    private static String toJson(ShipmentRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("orderId", request.orderId());
        List<Map<String, Object>> lines = new ArrayList<>();
        for (StockLine line : request.lines()) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("productId", line.productId());
            entry.put("quantity", line.quantity());
            lines.add(entry);
        }
        body.put("lines", lines);
        try {
            return MAPPER.writeValueAsString(body);
        } catch (JacksonException e) {
            throw new FulfilmentUnavailableException("the shipment request could not be written", e);
        }
    }

    private static ShipmentReceipt parse(String body, String expectedOrderId) {
        if (body == null || body.length() > MAX_BODY_CHARS) {
            throw new FulfilmentUnavailableException("the fulfilment service answered with an unusable body");
        }
        JsonNode root;
        try {
            root = MAPPER.readTree(body);
        } catch (JacksonException e) {
            // the parser text may quote the body: it is not attached
            throw new FulfilmentUnavailableException("the fulfilment service answered with malformed JSON");
        }
        if (root == null || !root.isObject()) {
            throw new FulfilmentUnavailableException("the fulfilment service answered with an unexpected JSON shape");
        }
        ShipmentReceipt receipt = new ShipmentReceipt(
                required(root, "shipmentId"),
                required(root, "orderId"),
                required(root, "carrier"),
                required(root, "trackingCode"),
                required(root, "status"));
        if (!receipt.orderId().equals(expectedOrderId)) {
            throw new FulfilmentUnavailableException("the fulfilment service answered for a different order");
        }
        return receipt;
    }

    private static String required(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString() || node.stringValue().isBlank()) {
            throw new FulfilmentUnavailableException("the fulfilment answer lacks the field " + field);
        }
        return node.stringValue();
    }
}
