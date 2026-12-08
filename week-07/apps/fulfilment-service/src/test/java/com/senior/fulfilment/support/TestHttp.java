package com.senior.fulfilment.support;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Test support (no Spring): a tiny blocking HTTP client over {@code java.net.http} for the context tests. HTTP/1.1 only, so
 * no h2c upgrade attempt is involved. The Host header the JDK sends for {@code http://127.0.0.1:PORT} is
 * {@code 127.0.0.1:PORT}, which the lab guard accepts.
 */
public final class TestHttp {

    /** JSON content type header. */
    public static final Map<String, String> JSON = Map.of("Content-Type", "application/json");
    /** The lab header of the guard. */
    public static final Map<String, String> LAB = Map.of("X-OrderTown-Lab", "1");

    /**
     * One answer.
     *
     * @param status  HTTP status
     * @param body    body text
     * @param headers response headers
     */
    public record Reply(int status, String body, HttpHeaders headers) {

        /**
         * First value of a response header.
         *
         * @param name header name
         * @return the value, or null when absent
         */
        public String header(String name) {
            return headers.firstValue(name).orElse(null);
        }
    }

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String baseUrl;

    /**
     * Creates a client for one server.
     *
     * @param baseUrl for example {@code http://127.0.0.1:54321}
     */
    public TestHttp(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * GET without headers.
     *
     * @param path path and query
     * @return the answer
     */
    public Reply get(String path) {
        return send("GET", path, null, Map.of());
    }

    /**
     * POST with the JSON content type.
     *
     * @param path path and query
     * @param body body text
     * @return the answer
     */
    public Reply postJson(String path, String body) {
        return send("POST", path, body, JSON);
    }

    /**
     * POST to a lab path with the lab header and no body.
     *
     * @param path path and query
     * @return the answer
     */
    public Reply postLab(String path) {
        return send("POST", path, null, LAB);
    }

    /**
     * Sends any request.
     *
     * @param method  HTTP method
     * @param path    path and query
     * @param body    body text, or null for none
     * @param headers request headers
     * @return the answer
     */
    public Reply send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(20))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        for (Map.Entry<String, String> header : headers.entrySet()) {
            builder.header(header.getKey(), header.getValue());
        }
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new Reply(response.statusCode(), response.body(), response.headers());
        } catch (IOException e) {
            throw new IllegalStateException("request failed: " + method + " " + path, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted: " + method + " " + path, e);
        }
    }
}
