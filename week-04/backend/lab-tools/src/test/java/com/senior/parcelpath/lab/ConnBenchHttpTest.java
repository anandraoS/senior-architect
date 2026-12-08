package com.senior.parcelpath.lab;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@code connbench} against a tiny in-test JDK HttpServer on an ephemeral loopback port (no external network).
 * The server records the client TCP port of every request, which is how the tests see connection reuse.
 * GENERATED / NOT EXECUTED.
 */
class ConnBenchHttpTest {

    private static final byte[] BODY = "{\"parcelId\":\"PP-000001\",\"status\":\"CREATED\"}"
            .getBytes(StandardCharsets.UTF_8);

    private HttpServer server;
    private ExecutorService executor;
    private final Set<Integer> remotePorts = ConcurrentHashMap.newKeySet();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/api/v1/parcels/PP-000001/tracking", exchange -> {
            remotePorts.add(exchange.getRemoteAddress().getPort());
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            // fixed Content-Length so the connection can be kept alive
            exchange.sendResponseHeaders(200, BODY.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(BODY);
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
    void h1NewOpensAFreshConnectionForEveryRequest() {
        LabTestSupport.Result result = LabTestSupport.run("connbench", "--mode", "h1-new", "--base", base(),
                "--requests", "20");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("h1-new", result.get("mode"));
        assertEquals("20", result.get("requests"));
        assertEquals("20", result.get("ok"), result.stdout());
        assertEquals("0", result.get("errors"));
        assertEquals("HTTP/1.1", result.get("http_version_seen"));
        assertEquals("done", result.get("result"));
        // 10 warm-up requests plus the 20 measured ones each used their own connection: at least 20 distinct ports
        assertTrue(remotePorts.size() >= 20, "distinct client ports: " + remotePorts.size());
    }

    @Test
    void h1KeepAliveReusesOneConnection() {
        LabTestSupport.Result result = LabTestSupport.run("connbench", "--mode", "h1-keepalive", "--base", base(),
                "--requests", "20");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("20", result.get("ok"), result.stdout());
        assertEquals("0", result.get("errors"));
        assertEquals("HTTP/1.1", result.get("http_version_seen"));
        assertTrue(remotePorts.size() <= 2, "distinct client ports: " + remotePorts.size());
        assertTrue(Double.parseDouble(result.get("p50_ms")) >= 0.0);
        assertTrue(Double.parseDouble(result.get("throughput_per_s")) > 0.0);
    }

    @Test
    void tlsModesNeedAnHttpsBaseAndACertificate() {
        // plain http base with a TLS mode, and https without --cacert: both are usage errors, nothing is sent
        LabTestSupport.Result wrongScheme = LabTestSupport.run("connbench", "--mode", "tls-h1", "--base", base(),
                "--cacert", "does-not-matter.pem");
        assertEquals(2, wrongScheme.status(), wrongScheme.stderr());

        LabTestSupport.Result noCert = LabTestSupport.run("connbench", "--mode", "tls-h2", "--base",
                "https://localhost:" + server.getAddress().getPort());
        assertEquals(2, noCert.status(), noCert.stderr());
        assertTrue(noCert.stderr().contains("--cacert"), noCert.stderr());

        LabTestSupport.Result plainWithHttps = LabTestSupport.run("connbench", "--mode", "h1-new", "--base",
                "https://localhost:" + server.getAddress().getPort());
        assertEquals(2, plainWithHttps.status(), plainWithHttps.stderr());
        assertEquals(0, remotePorts.size(), "usage errors must not send any request");
    }
}
