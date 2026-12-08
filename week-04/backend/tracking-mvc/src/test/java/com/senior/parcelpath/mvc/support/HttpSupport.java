package com.senior.parcelpath.mvc.support;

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
 * of {@link HttpClient} are converted to unchecked ones so the helper can be used inside lambdas; the static
 * {@link #sendWith} keeps them for tests that assert on connection failures.
 */
public final class HttpSupport {

    /** Status, body, headers and negotiated protocol version of one response. */
    public record Response(int status, String body, Map<String, List<String>> headers, HttpClient.Version version) {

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
    }

    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client;
    private final String base;
    private final Duration timeout;

    /** HTTP/1.1 client against {@code http://127.0.0.1:port}. */
    public HttpSupport(int port) {
        this("http://127.0.0.1:" + port, newClient(HttpClient.Version.HTTP_1_1), DEFAULT_TIMEOUT);
    }

    public HttpSupport(String baseUrl, HttpClient client, Duration timeout) {
        this.base = baseUrl;
        this.client = client;
        this.timeout = timeout;
    }

    /** A client with a connect timeout and the given preferred protocol version. */
    public static HttpClient newClient(HttpClient.Version version) {
        return HttpClient.newBuilder().version(version).connectTimeout(Duration.ofSeconds(5)).build();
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
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(timeout);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
            builder.setHeader("Content-Type", "application/json");
        }
        headers.forEach(builder::setHeader);
        try {
            return toResponse(client.send(builder.build(), HttpResponse.BodyHandlers.ofString()));
        } catch (IOException e) {
            throw new UncheckedIOException(method + " " + path + " failed: " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(method + " " + path + " was interrupted", e);
        }
    }

    /** One GET with an arbitrary client and absolute URL; connection and TLS failures stay checked exceptions. */
    public static Response sendWith(HttpClient client, String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(DEFAULT_TIMEOUT).GET().build();
        return toResponse(client.send(request, HttpResponse.BodyHandlers.ofString()));
    }

    private static Response toResponse(HttpResponse<String> response) {
        return new Response(response.statusCode(), response.body(), response.headers().map(), response.version());
    }
}
