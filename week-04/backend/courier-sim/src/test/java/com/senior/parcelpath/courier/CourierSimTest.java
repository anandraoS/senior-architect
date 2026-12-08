package com.senior.parcelpath.courier;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the courier simulator against a real server on an ephemeral loopback port, using the JDK HTTP client.
 * GENERATED / NOT EXECUTED. Every test starts its own simulator so counters and configuration never leak between tests.
 */
class CourierSimTest {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    private CourierSimMain.Handle sim;

    @BeforeEach
    void startSimulator() throws IOException {
        sim = CourierSimMain.start(0, 0);
    }

    @AfterEach
    void stopSimulator() {
        sim.stop();
    }

    @AfterAll
    static void closeClient() {
        CLIENT.close();
    }

    // ---------------------------------------------------------------- helpers

    private URI uri(String pathAndQuery) {
        return URI.create("http://127.0.0.1:" + sim.port() + pathAndQuery);
    }

    private HttpResponse<String> get(String pathAndQuery) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(pathAndQuery)).timeout(Duration.ofSeconds(10)).GET().build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String pathAndQuery) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(pathAndQuery)).timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.noBody()).build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /** Value of a numeric property of a flat JSON object. */
    private static long number(String json, String key) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\":(-?[0-9]+)").matcher(json);
        assertTrue(matcher.find(), "property " + key + " missing in " + json);
        return Long.parseLong(matcher.group(1));
    }

    private long stat(String key) {
        try {
            return number(get("/courier/stats").body(), key);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("stats request failed: " + e, e);
        }
    }

    /** Polls a condition every 10 ms for at most {@code timeoutMs}; polling is the only way to observe a server thread. */
    private static boolean waitFor(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            Thread.sleep(10);
        }
        return condition.getAsBoolean();
    }

    private static void assertJsonError(HttpResponse<String> response, int status, String code) {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.body().contains("\"status\":" + status), response.body());
        assertTrue(response.body().contains("\"error\":\"" + code + "\""), response.body());
        assertTrue(response.body().contains("\"message\":\""), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
    }

    // ---------------------------------------------------------------- tests

    @Test
    void etaHappyPath() throws Exception {
        HttpResponse<String> response = get("/courier/CR-01/eta?parcel=PP-000050");
        assertEquals(200, response.statusCode());
        assertEquals("{\"courierId\":\"CR-01\",\"parcelId\":\"PP-000050\",\"etaMinutes\":35}", response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
    }

    @Test
    void etaFormulaForThreeParcels() throws Exception {
        // etaMinutes = 15 + (index * 7) % 165
        assertEquals(15 + (1 * 7) % 165, number(get("/courier/CR-02/eta?parcel=PP-000001").body(), "etaMinutes"));
        assertEquals(15 + (100 * 7) % 165, number(get("/courier/CR-02/eta?parcel=PP-000100").body(), "etaMinutes"));
        assertEquals(15 + (999 * 7) % 165, number(get("/courier/CR-02/eta?parcel=PP-000999").body(), "etaMinutes"));
        // spelled out, so a wrong formula in both places cannot hide: 22, 55, 78
        assertEquals(22, number(get("/courier/CR-02/eta?parcel=PP-000001").body(), "etaMinutes"));
        assertEquals(55, number(get("/courier/CR-02/eta?parcel=PP-000100").body(), "etaMinutes"));
        assertEquals(78, number(get("/courier/CR-02/eta?parcel=PP-000999").body(), "etaMinutes"));
    }

    @Test
    void delayQueryOverridesDefaultDelayAndTakesAtLeastThatLong() throws Exception {
        // delayMs on the query is a delay that IS the thing under test: measured with a bounded tolerance.
        long start = System.nanoTime();
        HttpResponse<String> slow = get("/courier/CR-01/eta?parcel=PP-000001&delayMs=250");
        long slowMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(200, slow.statusCode());
        assertTrue(slowMs >= 240, "took only " + slowMs + " ms");

        // a simulator whose default is 5 s still answers at once when the query says delayMs=0
        CourierSimMain.Handle slowDefault = CourierSimMain.start(0, 5000);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + slowDefault.port()
                            + "/courier/CR-01/eta?parcel=PP-000001&delayMs=0"))
                    .timeout(Duration.ofSeconds(4)).GET().build();
            long begin = System.nanoTime();
            HttpResponse<String> fast = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            long fastMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - begin);
            assertEquals(200, fast.statusCode());
            assertTrue(fastMs < 2000, "delayMs=0 should override the 5 s default, took " + fastMs + " ms");
        } finally {
            slowDefault.stop();
        }
    }

    @Test
    void configChangesTheDefaultDelay() throws Exception {
        HttpResponse<String> config = post("/courier/config?delayMs=200");
        assertEquals(200, config.statusCode());
        assertEquals("{\"defaultDelayMs\":200}", config.body());
        assertEquals(200, stat("defaultDelayMs"));

        long start = System.nanoTime();
        HttpResponse<String> response = get("/courier/CR-01/eta?parcel=PP-000001");
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(200, response.statusCode());
        assertTrue(elapsedMs >= 190, "default delay not applied, took " + elapsedMs + " ms");

        assertEquals("{\"defaultDelayMs\":0}", post("/courier/config?delayMs=0").body());
    }

    @Test
    void invalidCourierIdIsRejected() throws Exception {
        assertJsonError(get("/courier/CR-1/eta?parcel=PP-000001"), 400, "invalid_request");
        assertJsonError(get("/courier/XX-01/eta?parcel=PP-000001"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-001/eta?parcel=PP-000001"), 400, "invalid_request");
        assertEquals(0, stat("requests"), "rejected requests are not counted");
    }

    @Test
    void invalidParcelIdIsRejected() throws Exception {
        assertJsonError(get("/courier/CR-01/eta"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-12"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=pp-000001"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-0000012"), 400, "invalid_request");
        assertEquals(0, stat("requests"));
    }

    @Test
    void invalidDelayIsRejected() throws Exception {
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-000001&delayMs=abc"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-000001&delayMs=-1"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-000001&delayMs=10001"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-000001&delayMs="), 400, "invalid_request");
        assertJsonError(post("/courier/config?delayMs=10001"), 400, "invalid_request");
        assertJsonError(post("/courier/config?delayMs=x"), 400, "invalid_request");
        assertJsonError(post("/courier/config"), 400, "invalid_request");
        assertEquals(0, stat("defaultDelayMs"), "a rejected config must not change the delay");
    }

    @Test
    void wrongMethodsAreRejectedWith405() throws Exception {
        assertJsonError(post("/courier/CR-01/eta?parcel=PP-000001"), 405, "method_not_allowed");
        assertJsonError(get("/courier/config?delayMs=5"), 405, "method_not_allowed");
        assertJsonError(get("/courier/stats/reset"), 405, "method_not_allowed");
        assertJsonError(post("/courier/health"), 405, "method_not_allowed");
        assertJsonError(post("/courier/stats"), 405, "method_not_allowed");
    }

    @Test
    void statsCountersAfterRequests() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertEquals(200, get("/courier/CR-01/eta?parcel=PP-000050").statusCode());
        }
        // completed is counted just after the last byte is written: poll instead of racing the server thread
        assertTrue(waitFor(() -> stat("completed") == 3 && stat("inFlight") == 0, 2000));
        String json = get("/courier/stats").body();
        assertEquals(3, number(json, "requests"));
        assertEquals(3, number(json, "completed"));
        assertEquals(0, number(json, "aborted"));
        assertEquals(0, number(json, "inFlight"));
        assertTrue(number(json, "maxInFlight") >= 1);
        assertEquals(0, number(json, "defaultDelayMs"));
        assertEquals(-1, number(json, "lastDeadlineHeaderMs"));
        // ?format is accepted and ignored
        assertEquals(200, get("/courier/stats?format=flat").statusCode());
    }

    @Test
    void resetClearsCountersButKeepsTheDefaultDelay() throws Exception {
        assertEquals("{\"defaultDelayMs\":30}", post("/courier/config?delayMs=30").body());
        assertEquals(200, get("/courier/CR-01/eta?parcel=PP-000001").statusCode());
        // completed() runs just before inFlight is decremented: wait for both so reset sees inFlight == 0
        assertTrue(waitFor(() -> stat("completed") == 1 && stat("inFlight") == 0, 2000));

        HttpResponse<String> reset = post("/courier/stats/reset");
        assertEquals(200, reset.statusCode());
        assertEquals("{\"status\":\"reset\"}", reset.body());

        String json = get("/courier/stats").body();
        assertEquals(0, number(json, "requests"));
        assertEquals(0, number(json, "completed"));
        assertEquals(0, number(json, "aborted"));
        assertEquals(0, number(json, "maxInFlight"));
        assertEquals(-1, number(json, "lastDeadlineHeaderMs"));
        assertEquals(30, number(json, "defaultDelayMs"));
    }

    @Test
    void healthIsUp() throws Exception {
        HttpResponse<String> response = get("/courier/health");
        assertEquals(200, response.statusCode());
        assertEquals("{\"status\":\"UP\"}", response.body());
    }

    @Test
    void deadlineHeaderIsRecordedButNotObeyed() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/courier/CR-01/eta?parcel=PP-000001&delayMs=200"))
                .header("X-Deadline-Ms", "50").timeout(Duration.ofSeconds(10)).GET().build();
        long start = System.nanoTime();
        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(200, response.statusCode(), "a deadline header must never shorten the answer");
        assertTrue(elapsedMs >= 190, "the simulator obeyed the header, took " + elapsedMs + " ms");
        assertEquals(50, stat("lastDeadlineHeaderMs"));

        HttpRequest garbage = HttpRequest.newBuilder(uri("/courier/CR-01/eta?parcel=PP-000001"))
                .header("X-Deadline-Ms", "soon").timeout(Duration.ofSeconds(10)).GET().build();
        assertEquals(200, CLIENT.send(garbage, HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(-1, stat("lastDeadlineHeaderMs"));

        assertEquals(200, get("/courier/CR-01/eta?parcel=PP-000001").statusCode());
        assertEquals(-1, stat("lastDeadlineHeaderMs"));
    }

    @Test
    void unknownPathsAreJson404() throws Exception {
        assertJsonError(get("/courier/CR-01/other?parcel=PP-000001"), 404, "not_found");
        assertJsonError(get("/courier/CR-01"), 404, "not_found");
        assertJsonError(get("/courier/healthx"), 404, "not_found");
    }

    @Test
    void abortedIsCountedWhenTheClientClosesItsSocketDuringTheDelay() throws Exception {
        byte[] request = ("GET /courier/CR-01/eta?parcel=PP-000001&delayMs=300 HTTP/1.1\r\n"
                + "Host: 127.0.0.1\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), sim.port())) {
            // SO_LINGER 0: close() sends a reset at once, so the server's later write fails deterministically
            socket.setSoLinger(true, 0);
            OutputStream out = socket.getOutputStream();
            out.write(request);
            out.flush();
            assertTrue(waitFor(() -> stat("inFlight") == 1, 2000), "request never reached the handler");
        } // socket closed here, while the server is still sleeping

        // the server notices only when it writes, after the remaining delay: poll for up to 2 s
        assertTrue(waitFor(() -> stat("aborted") >= 1, 2000), "abort was not counted");
        assertEquals(0, stat("completed"), "an aborted request must not count as completed");
        assertTrue(waitFor(() -> stat("inFlight") == 0, 2000));
    }

    @Test
    void maxInFlightReachesAtLeastFiveWithTenConcurrentRequests() throws Exception {
        List<CompletableFuture<HttpResponse<String>>> futures = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            HttpRequest request = HttpRequest.newBuilder(uri("/courier/CR-01/eta?parcel=PP-000050&delayMs=300"))
                    .timeout(Duration.ofSeconds(10)).GET().build();
            futures.add(CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString()));
        }
        CompletableFuture.allOf(futures.toArray(new CompletableFuture<?>[0])).get(15, TimeUnit.SECONDS);
        for (CompletableFuture<HttpResponse<String>> future : futures) {
            assertEquals(200, future.get().statusCode());
        }
        assertTrue(waitFor(() -> stat("completed") == 10, 2000));
        long max = stat("maxInFlight");
        assertTrue(max >= 5, "maxInFlight was only " + max);
        assertEquals(10, stat("requests"));
    }
}
