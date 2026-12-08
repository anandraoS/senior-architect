package com.senior.parcelpath.reactive.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Minimal blocking HTTP client for the tests (java.net.http, HTTP/1.1, loopback only, every call has a timeout). The checked
 * exceptions of {@link HttpClient} are converted to unchecked ones so helpers can be used inside lambdas. One instance can be
 * shared by many threads.
 */
public final class HttpSupport {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    /** Status, body and headers of one response. */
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

        public boolean bodyContains(String fragment) {
            return body.contains(fragment);
        }

        /** The body parsed as a JSON tree (fails the test with an exception when it is not JSON). */
        public JsonNode json() {
            return MAPPER.readTree(body);
        }

        /** The {@code error} code of a contract error body. */
        public String errorCode() {
            return json().get("error").asString();
        }
    }

    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String base;

    public HttpSupport(int port) {
        this.base = "http://127.0.0.1:" + port;
    }

    public String baseUrl() {
        return base;
    }

    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    public Response get(String path, Map<String, String> headers) {
        return send("GET", path, null, headers);
    }

    public Response post(String path, String body, Map<String, String> headers) {
        return send("POST", path, body, headers);
    }

    /**
     * Sends any method; a non-null body is sent as {@code application/json} unless the caller passes its own
     * {@code Content-Type} (caller headers replace the default).
     */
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
