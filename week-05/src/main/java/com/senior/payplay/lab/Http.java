package com.senior.payplay.lab;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Thin helper over the JDK {@link HttpClient} shared by the lab commands. GENERATED / NOT EXECUTED.
 *
 * <p>Choices that matter for a safe tool: HTTP/1.1 only, redirects are never followed (a 3xx answer is reported as it
 * is, so a server cannot steer the tool to another host), no system proxy is used (the target is always the local
 * machine), every request has a timeout, and a response body is read only up to {@link #MAX_BODY} bytes.
 */
final class Http {

    /** Upper bound of the response body that is kept (the API answers are far smaller). */
    static final int MAX_BODY = 65_536;

    private Http() {
    }

    /** Status code and (bounded) body text of one answer. */
    record Reply(int status, String body) {
    }

    /** A client for loopback targets; the caller closes it when done. */
    static HttpClient newClient() {
        return HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .proxy(HttpClient.Builder.NO_PROXY)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    /** GET {@code url}; {@code timeout} bounds the whole exchange until the headers arrive. */
    static Reply get(HttpClient client, String url, Duration timeout) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(timeout)
                .header("Accept", "application/json")
                .GET()
                .build();
        return send(client, request);
    }

    /**
     * POST a JSON body. {@code headerName} / {@code headerValue} add one extra header (idempotency key or signature);
     * the body publisher sets Content-Length.
     */
    static Reply postJson(HttpClient client, String url, byte[] body, String headerName, String headerValue,
                          Duration timeout) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header(headerName, headerValue)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .build();
        return send(client, request);
    }

    private static Reply send(HttpClient client, HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream in = response.body()) {
            byte[] bytes = in.readNBytes(MAX_BODY);
            return new Reply(response.statusCode(), new String(bytes, StandardCharsets.UTF_8));
        }
    }
}
