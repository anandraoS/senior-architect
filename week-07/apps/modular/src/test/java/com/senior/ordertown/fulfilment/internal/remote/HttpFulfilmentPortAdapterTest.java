package com.senior.ordertown.fulfilment.internal.remote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.ordertown.fulfilment.FulfilmentUnavailableException;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;
import com.senior.ordertown.shared.StockLine;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Adapter test (opens a socket, needs no Spring) of {@link HttpFulfilmentPort} against a fake service built on the JDK
 * {@link HttpServer}, bound to port 0 on the loopback address and stopped after each test. It pins the wire format of the
 * request, the tolerant reader (200 and 201 accepted, unknown fields ignored, required fields enforced) and every way a
 * remote call can fail: other status codes, malformed bodies, a slow server and a refused connection.
 *
 * <p>The slow-server and interruption tests block the fake handler on a latch that the test releases (no sleeps); every
 * test has a timeout.
 */
@Timeout(60)
class HttpFulfilmentPortAdapterTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final ShipmentRequest REQUEST =
            new ShipmentRequest("ORD-000001", List.of(new StockLine("P1", 2), new StockLine("P2", 1)));

    private HttpServer server;
    private String baseUrl;

    private volatile int status = 201;
    private volatile String responseBody = receiptJson("");
    private volatile boolean blocking;
    private final CountDownLatch arrived = new CountDownLatch(1);
    private final CountDownLatch release = new CountDownLatch(1);
    private final AtomicReference<String> method = new AtomicReference<>();
    private final AtomicReference<String> path = new AtomicReference<>();
    private final AtomicReference<String> contentType = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();

    private static String receiptJson(String extraFields) {
        return "{\"shipmentId\":\"SHP-000001\",\"orderId\":\"ORD-000001\",\"carrier\":\"SIMPOST\","
                + "\"trackingCode\":\"TRK-000001\",\"status\":\"SHIPPED\"" + extraFields + "}";
    }

    @BeforeEach
    void startFakeService() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0), 0);
        server.createContext("/", this::handle);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopFakeService() {
        release.countDown();
        server.stop(0);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            arrived.countDown();
            if (blocking) {
                try {
                    release.await(30, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            if (bytes.length == 0) {
                exchange.sendResponseHeaders(status, -1);
            } else {
                exchange.sendResponseHeaders(status, bytes.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            }
        } finally {
            exchange.close();
        }
    }

    private HttpFulfilmentPort port() {
        return new HttpFulfilmentPort(baseUrl, 500, 2000);
    }

    @Test
    void created201IsAcceptedAndMappedToAReceipt() {
        ShipmentReceipt receipt = port().ship(REQUEST);

        assertEquals("SHP-000001", receipt.shipmentId());
        assertEquals("ORD-000001", receipt.orderId());
        assertEquals("SIMPOST", receipt.carrier());
        assertEquals("TRK-000001", receipt.trackingCode());
        assertEquals("SHIPPED", receipt.status());
    }

    @Test
    void requestIsAJsonPostToTheShipmentsEndpointWithTheContractBody() throws Exception {
        port().ship(REQUEST);

        assertEquals("POST", method.get());
        assertEquals("/api/v1/shipments", path.get());
        assertEquals("application/json", contentType.get());
        JsonNode body = MAPPER.readTree(requestBody.get());
        assertEquals("ORD-000001", body.get("orderId").stringValue());
        assertEquals(2, body.get("lines").size());
        assertEquals("P1", body.get("lines").get(0).get("productId").stringValue());
        assertEquals(2, body.get("lines").get(0).get("quantity").intValue());
        assertEquals("P2", body.get("lines").get(1).get("productId").stringValue());
        assertEquals(1, body.get("lines").get(1).get("quantity").intValue());
        assertEquals(2, body.size());
    }

    @Test
    void ok200ReplayIsAcceptedToo() {
        status = 200;
        ShipmentReceipt receipt = port().ship(REQUEST);
        assertEquals("SHP-000001", receipt.shipmentId());
    }

    @Test
    void trailingSlashOfTheBaseUrlIsHandled() {
        ShipmentReceipt receipt = new HttpFulfilmentPort(baseUrl + "/", 500, 2000).ship(REQUEST);
        assertEquals("SHP-000001", receipt.shipmentId());
        assertEquals("/api/v1/shipments", path.get());
    }

    @Test
    void anUnknownFieldIsTolerated() {
        responseBody = receiptJson(",\"estimatedDeliveryDays\":2,\"extra\":{\"a\":[1,2]}");
        ShipmentReceipt receipt = port().ship(REQUEST);
        assertEquals("TRK-000001", receipt.trackingCode());
    }

    @Test
    void everyRequiredFieldIsEnforced() {
        for (String field : List.of("shipmentId", "orderId", "carrier", "trackingCode", "status")) {
            responseBody = receiptJson("").replaceFirst("\"" + field + "\":\"[^\"]*\",?", "")
                    .replace(",}", "}");
            assertFalse(responseBody.contains("\"" + field + "\""), "fixture for " + field);
            FulfilmentUnavailableException e =
                    assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST), field);
            assertTrue(e.getMessage().contains(field), "message names " + field);
        }
    }

    @Test
    void aBlankOrNonTextualFieldIsRejected() {
        responseBody = receiptJson("").replace("\"SHP-000001\"", "\"  \"");
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));

        responseBody = receiptJson("").replace("\"SHP-000001\"", "7");
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));

        responseBody = receiptJson("").replace("\"SIMPOST\"", "null");
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
    }

    @Test
    void status500BecomesUnavailableWithoutLeakingTheBody() {
        status = 500;
        responseBody = "{\"status\":500,\"error\":\"internal_error\",\"message\":\"secret-looking-detail\"}";
        FulfilmentUnavailableException e = assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
        assertTrue(e.getMessage().contains("500"));
        assertFalse(e.getMessage().contains("secret-looking-detail"));
    }

    @Test
    void status409BecomesUnavailable() {
        status = 409;
        responseBody = "{\"status\":409,\"error\":\"shipment_conflict\",\"message\":\"different lines\"}";
        FulfilmentUnavailableException e = assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
        assertTrue(e.getMessage().contains("409"));
    }

    @Test
    void status503BecomesUnavailable() {
        status = 503;
        responseBody = "{\"status\":503,\"error\":\"service_unavailable\",\"message\":\"down\"}";
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
    }

    @Test
    void aSuccessStatusOtherThan200Or201IsNotAccepted() {
        status = 202;
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
        status = 204;
        responseBody = "";
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
    }

    @Test
    void malformedJsonBecomesUnavailable() {
        responseBody = "{\"shipmentId\":";
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
    }

    @Test
    void trailingGarbageAfterTheJsonObjectIsRejected() {
        responseBody = receiptJson("") + " garbage";
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
    }

    @Test
    void emptyBodyOrNonObjectBodyBecomesUnavailable() {
        responseBody = "";
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
        responseBody = "[]";
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
        responseBody = "\"text\"";
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
    }

    @Test
    void aBodyLargerThanTheCapIsRejectedEvenWhenItIsValidJson() {
        responseBody = receiptJson(",\"padding\":\"" + "x".repeat(HttpFulfilmentPort.MAX_BODY_CHARS) + "\"");
        assertTrue(responseBody.length() > HttpFulfilmentPort.MAX_BODY_CHARS, "fixture is over the cap");
        FulfilmentUnavailableException e = assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
        assertFalse(e.getMessage().contains("xxxx"), "the body is never quoted");
    }

    @Test
    void aReceiptForAnotherOrderIsRejected() {
        responseBody = receiptJson("").replace("ORD-000001", "ORD-000002");
        assertThrows(FulfilmentUnavailableException.class, () -> port().ship(REQUEST));
    }

    @Test
    void aSlowServerBeyondTheReadTimeoutIsGivenUpOnWithinABound() {
        blocking = true;
        HttpFulfilmentPort shortTimeout = new HttpFulfilmentPort(baseUrl, 500, 300);

        long started = System.nanoTime();
        assertThrows(FulfilmentUnavailableException.class, () -> shortTimeout.ship(REQUEST));
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);

        assertTrue(elapsedMs < 5000, "gave up within a bound, took " + elapsedMs + " ms");
    }

    @Test
    void aRefusedConnectionBecomesUnavailable() throws Exception {
        int freePort;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByAddress(new byte[] {127, 0, 0, 1}))) {
            freePort = socket.getLocalPort();
        }
        HttpFulfilmentPort refused = new HttpFulfilmentPort("http://127.0.0.1:" + freePort, 500, 500);

        FulfilmentUnavailableException e = assertThrows(FulfilmentUnavailableException.class, () -> refused.ship(REQUEST));
        assertNotNull(e.getCause());
    }

    @Test
    void anInterruptedCallBecomesUnavailableAndRestoresTheInterruptFlag() throws Exception {
        blocking = true;
        AtomicReference<Throwable> thrown = new AtomicReference<>();
        AtomicReference<Boolean> flagAfter = new AtomicReference<>();
        Thread caller = new Thread(() -> {
            try {
                port().ship(REQUEST);
            } catch (Throwable t) {
                thrown.set(t);
            }
            flagAfter.set(Thread.currentThread().isInterrupted());
        }, "interrupted-caller");
        caller.start();

        assertTrue(arrived.await(20, TimeUnit.SECONDS), "the request reached the fake service");
        caller.interrupt();
        caller.join(20_000);

        assertFalse(caller.isAlive(), "the caller returned");
        assertTrue(thrown.get() instanceof FulfilmentUnavailableException, "unavailable, was " + thrown.get());
        assertEquals(Boolean.TRUE, flagAfter.get());
    }

    @Test
    void timeoutsMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new HttpFulfilmentPort(baseUrl, 0, 2000));
        assertThrows(IllegalArgumentException.class, () -> new HttpFulfilmentPort(baseUrl, 500, 0));
    }
}
