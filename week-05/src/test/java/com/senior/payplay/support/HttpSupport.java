package com.senior.payplay.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimal blocking HTTP client for the tests (java.net.http, loopback only, every call has a timeout). The checked exceptions
 * of {@link HttpClient} are converted to unchecked ones so the helper can be used inside lambdas.
 */
public final class HttpSupport {

    /**
     * Status, body and headers of one response.
     *
     * @param status  HTTP status
     * @param body    response body as text
     * @param headers response headers
     */
    public record Response(int status, String body, Map<String, List<String>> headers) {

        /** First value of a header (case-insensitive name) or null. */
        public String header(String name) {
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
                    return entry.getValue().get(0);
                }
            }
            return null;
        }

        /** True when the body contains the fragment. */
        public boolean bodyContains(String fragment) {
            return body.contains(fragment);
        }
    }

    /** Per-request timeout; longer than the slowest simulated provider call plus the largest waitMs. */
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String base;

    /**
     * Creates a client against {@code http://127.0.0.1:port}.
     *
     * @param port the server port
     */
    public HttpSupport(int port) {
        this.base = "http://127.0.0.1:" + port;
    }

    /** GET. */
    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    /** GET with extra headers. */
    public Response get(String path, Map<String, String> headers) {
        return send("GET", path, null, headers);
    }

    /** POST; a non-null body is sent as application/json unless the headers carry their own Content-Type. */
    public Response post(String path, String body, Map<String, String> headers) {
        return send("POST", path, body, headers);
    }

    /** Any method; caller headers replace the defaults. */
    public Response send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(DEFAULT_TIMEOUT);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
            builder.setHeader("Content-Type", "application/json");
        }
        headers.forEach(builder::setHeader);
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
