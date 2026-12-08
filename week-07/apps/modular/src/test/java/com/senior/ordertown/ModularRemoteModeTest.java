package com.senior.ordertown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.senior.ordertown.contract.ContractClient;
import com.senior.ordertown.contract.Json;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;

/**
 * Role: Spring context test of the EXTRACTED fulfilment: the modular app runs with
 * {@code ordertown.fulfilment.mode=remote} against a fake shipment service (a JDK {@code HttpServer} on port 0, started
 * once in {@code @BeforeAll}, its URL injected with {@code @DynamicPropertySource}). The fake speaks the contract of the
 * real service (brief 3.2): 201 with the shipment, replay 200 for the same order, 503 in mode FAIL, an extra field in
 * mode EVOLVED, garbage in mode MALFORMED. It has its own Spring context (different properties than the other test
 * classes), so the extraction is shown without any change to the subscribers, events or other modules.
 *
 * <p>What is asserted: parity with the in-process numbers; a 503 leaves the order INVOICED (201 still) with the delivery
 * recorded FAILED; recovery by {@code redeliver-failed} ships exactly once; the tolerant reader ignores an unknown
 * field; a malformed body is a failure, not a crash. UNVERIFIED (C-01): the package names of {@code LocalServerPort}
 * and of {@code DynamicPropertySource} in Spring Boot 4.0.0 and Spring Framework 7.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"ordertown.lab.enabled=true", "ordertown.fulfilment.mode=remote"})
@Timeout(120)
class ModularRemoteModeTest {

    private static final Map<String, String> LAB = Map.of("X-OrderTown-Lab", "1");
    private static final String STANDARD_ORDER =
            "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2}]}";

    private static final String NORMAL = "NORMAL";
    private static final String FAIL = "FAIL";
    private static final String EVOLVED = "EVOLVED";
    private static final String MALFORMED = "MALFORMED";

    // ---- the fake shipment service (state shared with its handler threads)
    private static HttpServer fake;
    private static volatile String fakeMode = NORMAL;
    private static final AtomicInteger POSTS = new AtomicInteger();
    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    private static final Map<String, String> SHIPMENTS = new LinkedHashMap<>();
    private static volatile String lastRequestBody = "";

    @BeforeAll
    static void startFake() throws IOException {
        // warm up the JSON reader the fake uses, so that its first answer is not slowed by class loading
        // (the application's remote client waits at most read-timeout-ms = 2000 for each answer)
        Json.tree("{}");
        fake = HttpServer.create(new InetSocketAddress(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0), 0);
        fake.createContext("/api/v1/shipments", ModularRemoteModeTest::handle);
        fake.start();
    }

    @AfterAll
    static void stopFake() {
        if (fake != null) {
            fake.stop(0);
        }
    }

    @DynamicPropertySource
    static void fulfilmentUrl(DynamicPropertyRegistry registry) {
        registry.add("ordertown.fulfilment.url", () -> "http://127.0.0.1:" + fake.getAddress().getPort());
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            byte[] request = exchange.getRequestBody().readAllBytes();
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            if ("POST".equals(method)) {
                POSTS.incrementAndGet();
                lastRequestBody = new String(request, StandardCharsets.UTF_8);
            }
            if (FAIL.equals(fakeMode)) {
                reply(exchange, 503, "{\"status\":503,\"error\":\"service_unavailable\",\"message\":\"fake is down\"}");
            } else if (MALFORMED.equals(fakeMode)) {
                reply(exchange, 201, "this is not json");
            } else if ("POST".equals(method)) {
                String orderId = Json.str(Json.tree(lastRequestBody), "orderId");
                synchronized (SHIPMENTS) {
                    String existing = SHIPMENTS.get(orderId);
                    if (existing != null) {
                        exchange.getResponseHeaders().add("Idempotent-Replay", "true");
                        reply(exchange, 200, existing);
                    } else {
                        int n = SEQUENCE.incrementAndGet();
                        String shipment = "{\"shipmentId\":\"" + id("SHP-", n) + "\",\"orderId\":\"" + orderId
                                + "\",\"carrier\":\"SIMPOST\",\"trackingCode\":\"" + id("TRK-", n)
                                + "\",\"status\":\"SHIPPED\""
                                + (EVOLVED.equals(fakeMode) ? ",\"estimatedDeliveryDays\":2" : "") + "}";
                        SHIPMENTS.put(orderId, shipment);
                        reply(exchange, 201, shipment);
                    }
                }
            } else if ("GET".equals(method)) {
                String orderId = path.substring(path.lastIndexOf('/') + 1);
                synchronized (SHIPMENTS) {
                    String existing = SHIPMENTS.get(orderId);
                    if (existing == null) {
                        reply(exchange, 404, "{\"status\":404,\"error\":\"shipment_not_found\",\"message\":\"none\"}");
                    } else {
                        reply(exchange, 200, existing);
                    }
                }
            } else {
                reply(exchange, 405, "{\"status\":405,\"error\":\"method_not_allowed\",\"message\":\"no\"}");
            }
        }
    }

    private static String id(String prefix, int n) {
        return prefix + String.format("%06d", n);
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static int shipmentsHeldByTheFake() {
        synchronized (SHIPMENTS) {
            return SHIPMENTS.size();
        }
    }

    // ---- the application under test

    @LocalServerPort
    int port;

    private ContractClient client;

    @BeforeEach
    void resetEverything() {
        client = new ContractClient("http://127.0.0.1:" + port);
        fakeMode = NORMAL;
        POSTS.set(0);
        SEQUENCE.set(0);
        lastRequestBody = "";
        synchronized (SHIPMENTS) {
            SHIPMENTS.clear();
        }
        assertEquals(200, client.post("/lab/reset", null, LAB).status());
        assertEquals(200, client.post("/lab/fail?listener=none", null, LAB).status());
    }

    @AfterEach
    void restoreTheFake() {
        fakeMode = NORMAL;
        if (client != null) {
            client.post("/lab/fail?listener=none", null, LAB);
        }
    }

    private JsonNode getJson(String path) {
        ContractClient.Response response = client.get(path);
        assertEquals(200, response.status(), "GET " + path + " answered " + response.body());
        return Json.tree(response.body());
    }

    private JsonNode placeStandardOrder() {
        ContractClient.Response response = client.post("/api/v1/orders", STANDARD_ORDER, Map.of());
        assertEquals(201, response.status(), "POST /orders answered " + response.body());
        return Json.tree(response.body());
    }

    private JsonNode redeliverFailed() {
        ContractClient.Response response = client.post("/lab/redeliver-failed", null, LAB);
        assertEquals(200, response.status(), response.body());
        return Json.tree(response.body());
    }

    private String orderStatus() {
        return Json.str(getJson("/api/v1/orders/ORD-000001"), "status");
    }

    private void assertStock(int onHand, int reserved, int available) {
        JsonNode stock = getJson("/api/v1/stock/P1");
        assertEquals((long) onHand, Json.num(stock, "onHand"));
        assertEquals((long) reserved, Json.num(stock, "reserved"));
        assertEquals((long) available, Json.num(stock, "available"));
    }

    private static String deliveryStatus(JsonNode event, String subscriber) {
        JsonNode deliveries = event.path("deliveries");
        for (int i = 0; i < deliveries.size(); i++) {
            if (subscriber.equals(Json.str(deliveries.path(i), "subscriber"))) {
                return Json.str(deliveries.path(i), "status");
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ parity

    @Test
    void labInfoReportsTheRemoteMode() {
        JsonNode info = getJson("/lab/info");
        assertEquals("remote", Json.str(info, "fulfilmentMode"));
        assertEquals("modular", Json.str(info, "application"));
    }

    @Test
    void standardOrderInRemoteModeGivesTheSameNumbersAsInProcess() {
        JsonNode order = placeStandardOrder();
        assertEquals("ORD-000001", Json.str(order, "orderId"));
        assertEquals("SHIPPED", Json.str(order, "status"));
        assertEquals(50000L, Json.num(order, "totalMinor"));

        JsonNode invoice = getJson("/api/v1/invoices/ORD-000001");
        assertEquals("INV-000001", Json.str(invoice, "invoiceId"));
        assertEquals(9000L, Json.num(invoice, "taxMinor"));
        assertEquals(59000L, Json.num(invoice, "totalMinor"));

        JsonNode shipment = getJson("/api/v1/shipments/ORD-000001");
        assertEquals("SHP-000001", Json.str(shipment, "shipmentId"));
        assertEquals("TRK-000001", Json.str(shipment, "trackingCode"));
        assertEquals("SIMPOST", Json.str(shipment, "carrier"));
        assertEquals("SHIPPED", Json.str(shipment, "status"));
        assertStock(3, 0, 3);
        assertTrue(Json.bool(getJson("/lab/consistency"), "consistent"));

        // the shipment really was created by the other process, from the lines of the order
        assertEquals(1, POSTS.get());
        assertEquals(1, shipmentsHeldByTheFake());
        JsonNode sent = Json.tree(lastRequestBody);
        assertEquals("ORD-000001", Json.str(sent, "orderId"));
        assertEquals("P1", Json.str(sent.path("lines").path(0), "productId"));
        assertEquals(2L, Json.num(sent.path("lines").path(0), "quantity"));
    }

    // ------------------------------------------------------------------ failure and recovery

    @Test
    void serviceUnavailableLeavesTheOrderInvoicedWithTheDeliveryFailed() {
        fakeMode = FAIL;
        JsonNode order = placeStandardOrder();
        assertEquals("INVOICED", Json.str(order, "status"));
        assertEquals(59000L, Json.num(getJson("/api/v1/invoices/ORD-000001"), "totalMinor"));
        assertEquals(404, client.get("/api/v1/shipments/ORD-000001").status());
        assertStock(5, 2, 3);
        assertEquals(1, POSTS.get(), "exactly one attempt: the client has no retry");

        JsonNode events = getJson("/lab/events").path("events");
        assertEquals(2, events.size());
        assertEquals("InvoiceIssued", Json.str(events.path(1), "type"));
        assertEquals("FAILED", deliveryStatus(events.path(1), "fulfilment"));
        assertEquals("DELIVERED", deliveryStatus(events.path(1), "billing"));

        JsonNode report = getJson("/lab/consistency");
        assertTrue(Json.bool(report, "consistent"), "a stuck order is not a violation");
        assertEquals(1L, Json.num(report, "stuckOrders"));
    }

    @Test
    void redeliverFailedWhileTheServiceIsStillDownKeepsTheOrderInvoiced() {
        fakeMode = FAIL;
        placeStandardOrder();

        JsonNode result = redeliverFailed();
        assertEquals(1L, Json.num(result, "stillFailing"));
        assertEquals("INVOICED", orderStatus());
        assertEquals(0, shipmentsHeldByTheFake());
        assertEquals(2, POSTS.get(), "one more attempt by the redelivery");
    }

    @Test
    void afterTheServiceRecoversRedeliverFailedShipsTheOrderExactlyOnce() {
        fakeMode = FAIL;
        placeStandardOrder();
        assertEquals("INVOICED", orderStatus());

        fakeMode = NORMAL;
        JsonNode result = redeliverFailed();
        assertEquals(1L, Json.num(result, "redelivered"));
        assertEquals(0L, Json.num(result, "stillFailing"));

        assertEquals("SHIPPED", orderStatus());
        assertEquals("SHP-000001", Json.str(getJson("/api/v1/shipments/ORD-000001"), "shipmentId"));
        assertStock(3, 0, 3);
        assertEquals(1, shipmentsHeldByTheFake());
        assertEquals(2, POSTS.get(), "the failed attempt and the successful one");
        assertEquals(3, getJson("/lab/events").path("events").size());
        assertTrue(Json.bool(getJson("/lab/consistency"), "consistent"));
    }

    @Test
    void redeliveringInvoiceIssuedAfterShippingCreatesNoSecondRemoteShipment() {
        placeStandardOrder();
        assertEquals(1, shipmentsHeldByTheFake());

        ContractClient.Response response = client.post("/lab/redeliver?eventId=EVT-000002", null, LAB);
        assertEquals(200, response.status(), response.body());

        assertEquals(1, shipmentsHeldByTheFake());
        assertEquals(1, getJson("/api/v1/shipments").path("shipments").size());
        assertEquals("SHIPPED", orderStatus());
    }

    // ------------------------------------------------------------------ tolerant reader and bad answers

    @Test
    void anEvolvedShipmentWithAnUnknownFieldIsReadTolerantlyAndTheFieldDoesNotLeak() {
        fakeMode = EVOLVED;
        JsonNode order = placeStandardOrder();
        assertEquals("SHIPPED", Json.str(order, "status"));

        ContractClient.Response shipment = client.get("/api/v1/shipments/ORD-000001");
        assertEquals(200, shipment.status(), shipment.body());
        assertEquals("SHP-000001", Json.str(Json.tree(shipment.body()), "shipmentId"));
        assertFalse(shipment.body().contains("estimatedDeliveryDays"),
                "the monolith's own shipment view does not expose the unknown field: " + shipment.body());
    }

    @Test
    void aMalformedAnswerIsAFailedDeliveryAndNotACrash() {
        fakeMode = MALFORMED;
        ContractClient.Response response = client.post("/api/v1/orders", STANDARD_ORDER, Map.of());
        assertEquals(201, response.status(), response.body());
        assertEquals("INVOICED", Json.str(Json.tree(response.body()), "status"));
        assertEquals("FAILED", deliveryStatus(getJson("/lab/events").path("events").path(1), "fulfilment"));
        assertEquals(404, client.get("/api/v1/shipments/ORD-000001").status());
    }
}
