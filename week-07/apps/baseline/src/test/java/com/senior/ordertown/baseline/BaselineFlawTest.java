package com.senior.ordertown.baseline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.ordertown.contract.ContractClient;
import com.senior.ordertown.contract.Json;

import tools.jackson.databind.JsonNode;

/**
 * Spring context test that PINS the baseline flaws through HTTP. These tests describe behaviour that must NEVER be copied:
 * an injected failure in the middle of the synchronous call chain leaves a half-applied order and nothing heals it except a
 * manual cancel. The modular app answers the same situation with 201, a recorded FAILED delivery and a redelivery.
 *
 * <p>Same context configuration as {@code BaselineContractTest} (lab enabled), so Spring caches one context. Every test
 * resets the application and disarms the failure before and after. UNVERIFIED (C-01): the Boot 4 package of
 * {@code LocalServerPort}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"ordertown.lab.enabled=true"})
class BaselineFlawTest {

    private static final Map<String, String> LAB = Map.of("X-OrderTown-Lab", "1");
    private static final String STANDARD_ORDER =
            "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2}]}";

    @LocalServerPort
    int port;

    private ContractClient client;

    @BeforeEach
    void resetApplication() {
        client = new ContractClient("http://127.0.0.1:" + port);
        assertEquals(200, client.post("/lab/reset", null, LAB).status());
        assertEquals(200, client.post("/lab/fail?listener=none", null, LAB).status());
    }

    @AfterEach
    void disarmFailure() {
        client.post("/lab/fail?listener=none", null, LAB);
    }

    private void arm(String listener) {
        assertEquals(200, client.post("/lab/fail?listener=" + listener, null, LAB).status());
    }

    private ContractClient.Response order() {
        return client.post("/api/v1/orders", STANDARD_ORDER, Map.of());
    }

    private JsonNode get(String path) {
        ContractClient.Response response = client.get(path);
        assertEquals(200, response.status(), path + " " + response.body());
        return Json.tree(response.body());
    }

    private JsonNode p1Stock() {
        return get("/api/v1/stock/P1");
    }

    @Test
    void billingFailureAnswers500OrderFailedInTheContractErrorBody() {
        arm("billing");

        ContractClient.Response response = order();

        assertEquals(500, response.status());
        JsonNode body = Json.tree(response.body());
        assertEquals(List.of("status", "error", "message"), Json.names(body));
        assertEquals(500, Json.num(body, "status"));
        assertEquals("order_failed", Json.str(body, "error"));
    }

    @Test
    void billingFailureLeavesOneConfirmedOrderWithReservedStockAndNoInvoice() {
        arm("billing");
        assertEquals(500, order().status());

        JsonNode orders = get("/api/v1/orders").path("orders");
        assertEquals(1, orders.size());
        assertEquals("CONFIRMED", Json.str(orders.get(0), "status"));
        assertEquals("ORD-000001", Json.str(orders.get(0), "orderId"));

        JsonNode stock = p1Stock();
        assertEquals(5, Json.num(stock, "onHand"));
        assertEquals(2, Json.num(stock, "reserved"));
        assertEquals(3, Json.num(stock, "available"));

        assertEquals(0, get("/api/v1/invoices").path("invoices").size());
        assertEquals(0, get("/api/v1/shipments").path("shipments").size());
        assertEquals(404, client.get("/api/v1/invoices/ORD-000001").status());
    }

    @Test
    void billingFailureIsReportedAsAStuckOrderNotAsAViolation() {
        arm("billing");
        assertEquals(500, order().status());

        JsonNode report = get("/lab/consistency");

        assertTrue(Json.bool(report, "consistent"), report.toString());
        assertEquals(0, report.path("violations").size());
        assertEquals(1, Json.num(report, "stuckOrders"));
        assertEquals(1, Json.num(report, "orders"));
        assertEquals(0, Json.num(report, "invoices"));
        assertEquals(0, Json.num(report.path("duplicateEventsIgnored"), "billing"));
    }

    @Test
    void theInjectedFailureIsStickyAndEveryNewOrderIsStuckToo() {
        arm("billing");
        assertEquals(500, order().status());
        assertEquals(500, order().status());

        JsonNode orders = get("/api/v1/orders").path("orders");
        assertEquals(2, orders.size());
        assertEquals("CONFIRMED", Json.str(orders.get(0), "status"));
        assertEquals("CONFIRMED", Json.str(orders.get(1), "status"));
        assertEquals(4, Json.num(p1Stock(), "reserved"));
        assertEquals(2, Json.num(get("/lab/consistency"), "stuckOrders"));
        // there is no redelivery: disarming heals nothing
        arm("none");
        assertEquals("CONFIRMED", Json.str(get("/api/v1/orders/ORD-000001"), "status"));
    }

    @Test
    void onlyAManualCancelHealsTheHalfAppliedOrder() {
        arm("billing");
        assertEquals(500, order().status());
        arm("none");

        ContractClient.Response cancel = client.post("/api/v1/orders/ORD-000001/cancel", null, Map.of());

        assertEquals(200, cancel.status());
        assertEquals("CANCELLED", Json.str(Json.tree(cancel.body()), "status"));
        JsonNode stock = p1Stock();
        assertEquals(0, Json.num(stock, "reserved"));
        assertEquals(5, Json.num(stock, "available"));
        JsonNode report = get("/lab/consistency");
        assertTrue(Json.bool(report, "consistent"), report.toString());
        assertEquals(0, Json.num(report, "stuckOrders"));
    }

    @Test
    void fulfilmentFailureLeavesAnInvoicedOrderWithoutShipmentThatCannotBeCancelled() {
        arm("fulfilment");

        ContractClient.Response response = order();

        assertEquals(500, response.status());
        assertEquals("order_failed", Json.str(Json.tree(response.body()), "error"));
        assertEquals("INVOICED", Json.str(get("/api/v1/orders/ORD-000001"), "status"));
        assertEquals(59000, Json.num(get("/api/v1/invoices/ORD-000001"), "totalMinor"));
        assertEquals(404, client.get("/api/v1/shipments/ORD-000001").status());
        assertEquals(2, Json.num(p1Stock(), "reserved"));
        JsonNode report = get("/lab/consistency");
        assertTrue(Json.bool(report, "consistent"), report.toString());
        assertEquals(1, Json.num(report, "stuckOrders"));

        ContractClient.Response cancel = client.post("/api/v1/orders/ORD-000001/cancel", null, Map.of());
        assertEquals(409, cancel.status());
        assertEquals("invalid_transition", Json.str(Json.tree(cancel.body()), "error"));
    }

    @Test
    void validationAndStockChecksRejectBeforeTheChainSoAnArmedFailureDoesNotShowThrough() {
        arm("billing");

        ContractClient.Response malformed = client.post("/api/v1/orders", "{\"customerId\":\"C-100\"}", Map.of());
        ContractClient.Response tooMany = client.post("/api/v1/orders",
                "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":6}]}", Map.of());

        assertEquals(400, malformed.status());
        assertEquals("invalid_request", Json.str(Json.tree(malformed.body()), "error"));
        assertEquals(422, tooMany.status());
        assertEquals("insufficient_stock", Json.str(Json.tree(tooMany.body()), "error"));
        assertEquals(0, Json.num(p1Stock(), "reserved"));
        assertEquals(0, get("/api/v1/orders").path("orders").size());
    }

    @Test
    void thereIsNoRedeliveryNoEventLogAndOnlyTheBillingAndFulfilmentCallsCanBeArmed() {
        assertEquals(404, client.post("/lab/redeliver?eventId=EVT-000001", null, LAB).status());
        assertEquals(404, client.post("/lab/redeliver-failed", null, LAB).status());
        assertEquals(404, client.get("/lab/events").status());
        assertEquals("not_found", Json.str(Json.tree(client.get("/lab/events").body()), "error"));

        assertEquals(400, client.post("/lab/fail?listener=inventory", null, LAB).status());
        assertEquals(400, client.post("/lab/fail?listener=ordering", null, LAB).status());
        assertEquals(400, client.post("/lab/fail?listener=whatever", null, LAB).status());
        assertEquals(400, client.post("/lab/fail", null, LAB).status());
        assertEquals("none", Json.str(get("/lab/info"), "failingListener"));
        assertEquals("baseline", Json.str(get("/lab/info"), "application"));
    }
}
