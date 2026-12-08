package com.senior.parcelpath.lab;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@code slowload} against an in-test JDK HttpServer whose ETA endpoint answers after 100 ms (the delay is the
 * simulated slow courier). The tests assert counts and a generous wall-time bound, not precise latencies.
 * GENERATED / NOT EXECUTED.
 */
class SlowLoadTest {

    private static final byte[] ETA = "{\"parcelId\":\"PP-000050\",\"courierId\":\"CR-01\",\"etaMinutes\":35,\"source\":\"courier\"}"
            .getBytes(StandardCharsets.UTF_8);

    private HttpServer server;
    private ExecutorService executor;
    private final AtomicInteger served = new AtomicInteger();
    private final AtomicReference<String> lastDeadlineHeader = new AtomicReference<>();
    private volatile int answerStatus = 200;
    private volatile long delayMs = 100;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/api/v1/parcels/", exchange -> {
            try {
                served.incrementAndGet();
                lastDeadlineHeader.set(exchange.getRequestHeaders().getFirst("X-Deadline-Ms"));
                try {
                    Thread.sleep(delayMs); // the simulated slow courier: the delay is the thing under test
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                byte[] body = answerStatus == 200
                        ? ETA
                        : ("{\"status\":" + answerStatus + ",\"error\":\"x\",\"message\":\"y\"}")
                                .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(answerStatus, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            } finally {
                exchange.close();
            }
        });
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(executor);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        executor.shutdownNow();
    }

    private String base() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Test
    void twentyRequestsAtConcurrencyTenAllSucceedQuickly() {
        LabTestSupport.Result result = LabTestSupport.run("slowload", "--base", base(), "--requests", "20",
                "--concurrency", "10", "--parcel", "PP-000050");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("20", result.get("requests"));
        assertEquals("20", result.get("ok_200"), result.stdout());
        assertEquals("0", result.get("errors"));
        assertEquals("0", result.get("client_timeouts"));
        assertEquals("0", result.get("deadline_504"));
        assertEquals("0", result.get("other"));
        assertEquals("done", result.get("result"));
        long elapsed = Long.parseLong(result.get("elapsed_ms"));
        // two waves of 100 ms plus connection setup; 1500 ms leaves a wide margin for a slow machine
        assertTrue(elapsed < 1500, "elapsed_ms=" + elapsed);
        assertTrue(Double.parseDouble(result.get("p50_ms")) >= 90.0, "p50_ms=" + result.get("p50_ms"));
        assertEquals(20, served.get());
    }

    @Test
    void deadlineHeaderIsSentAndStatusesAreClassified() {
        answerStatus = 504;
        delayMs = 0;
        LabTestSupport.Result result = LabTestSupport.run("slowload", "--base", base(), "--requests", "6",
                "--concurrency", "3", "--deadline-ms", "500");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("6", result.get("deadline_504"), result.stdout());
        assertEquals("0", result.get("ok_200"));
        assertEquals("0", result.get("errors"));
        assertEquals("500", lastDeadlineHeader.get());
    }

    @Test
    void clientTimeoutsAreCountedAsErrorsAndTimeouts() {
        delayMs = 600; // longer than the 150 ms client timeout below: every request times out on the client side
        LabTestSupport.Result result = LabTestSupport.run("slowload", "--base", base(), "--requests", "4",
                "--concurrency", "4", "--client-timeout-ms", "150");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("0", result.get("ok_200"));
        assertEquals("4", result.get("errors"), result.stdout());
        assertEquals("4", result.get("client_timeouts"), result.stdout());
    }

    @Test
    void timeoutDetectionWalksTheCauseChain() {
        assertTrue(SlowLoadCommand.isTimeout(new HttpTimeoutException("request timed out")));
        assertTrue(SlowLoadCommand.isTimeout(new IOException("wrapper", new HttpTimeoutException("inner"))));
        assertFalse(SlowLoadCommand.isTimeout(new IOException("connection refused")));
    }
}
