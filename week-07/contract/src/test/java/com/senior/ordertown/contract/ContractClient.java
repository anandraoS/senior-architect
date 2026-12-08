package com.senior.ordertown.contract;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimal blocking HTTP client of the shared black-box contract suites (role: test fixture, not production code).
 *
 * <p>It uses only the JDK ({@code java.net.http}) and has no Spring import, so the same suites run against the modular
 * app, the baseline and the fulfilment service without sharing a single class with the code under test. The checked
 * exceptions of {@link HttpClient} are converted to unchecked ones so that the helper can be used inside lambdas and
 * executor tasks. The instance is thread safe (the JDK client is), which the parallel-order tests rely on.
 *
 * <p>Restricted headers ({@code Host}, {@code Content-Length}, {@code Connection}, ...) cannot be set through
 * {@code java.net.http}; the client therefore always sends the natural {@code Host} of the base URL, which the lab guard
 * of brief section 3.1 accepts.
 */
public final class ContractClient {

    /**
     * Status, body and headers of one response.
     *
     * @param status  HTTP status code
     * @param body    response body as text (empty string when the response has no body)
     * @param headers response headers as delivered by the JDK client
     */
    public record Response(int status, String body, Map<String, List<String>> headers) {

        /** First value of a header (name compared case-insensitively) or null when the header is absent. */
        public String header(String name) {
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
                    return entry.getValue().get(0);
                }
            }
            return null;
        }
    }

    /** Per-request timeout: every call is bounded so that a hung server fails a test instead of blocking the build. */
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String base;

    /**
     * Creates a client for one server.
     *
     * @param baseUrl scheme, host and port such as {@code http://127.0.0.1:20701}; a trailing slash is removed
     */
    public ContractClient(String baseUrl) {
        this.base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /** GET without extra headers. */
    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    /** POST; a non-null body is sent as {@code application/json} unless the headers carry their own Content-Type. */
    public Response post(String path, String body, Map<String, String> headers) {
        return send("POST", path, body, headers);
    }

    /**
     * Sends any method. A null body means no request body; a non-null body (also the empty string) is sent as UTF-8 with
     * Content-Type {@code application/json}, which a caller header of the same name replaces.
     */
    public Response send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(TIMEOUT);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
            builder.setHeader("Content-Type", "application/json");
        }
        for (Map.Entry<String, String> header : headers.entrySet()) {
            builder.setHeader(header.getKey(), header.getValue());
        }
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body(), response.headers().map());
        } catch (IOException e) {
            throw new UncheckedIOException(method + " " + path + " failed: " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(method + " " + path + " was interrupted", e);
        }
    }
}
