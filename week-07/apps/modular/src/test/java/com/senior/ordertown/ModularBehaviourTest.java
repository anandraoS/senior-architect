package com.senior.ordertown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.ordertown.contract.ContractClient;
import com.senior.ordertown.contract.Json;

import tools.jackson.databind.JsonNode;

/**
 * Role: Spring context test of the EVENT-DRIVEN behaviour of the modular app, driven only through HTTP and the lab
 * endpoints (no internal class is touched, so the test respects the module boundaries it documents). Scope: the standard
 * order and its event log; a listener failure per subscriber (billing, fulfilment, inventory, ordering) with the resulting
 * states and the consistency report; healing with {@code redeliver-failed} step by step; duplicate events (idempotent
 * consumers); cancellation with late events; the sticky failure switch; the lab reset; the lab guard.
 *
 * <p>The failure switch is thrown by the bus BEFORE the subscriber code runs, so an armed subscriber misses EVERY event
 * (also the types it would ignore) and every missed delivery is recorded FAILED. The context properties equal those of
 * {@code ModularContractTest}, so both classes share one cached context; state is reset before each test and the failure
 * switch is cleared after each test. UNVERIFIED (C-01): the package of {@code LocalServerPort} in Spring Boot 4.0.0.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"ordertown.lab.enabled=true"})
@Timeout(120)
class ModularBehaviourTest {

    private static final Map<String, String> LAB = Map.of("X-OrderTown-Lab", "1");
    private static final String STANDARD_ORDER = orderBody("C-100", "P1", 2);

    @LocalServerPort
    int port;

    private ContractClient client;

    @BeforeEach
    void resetTheLab() {
        client = new ContractClient("http://127.0.0.1:" + port);
        assertEquals(200, labPost("/lab/reset").status());
        assertEquals(200, labPost("/lab/fail?listener=none").status());
    }

    @AfterEach
    void disarmTheFailureSwitch() {
        labPost("/lab/fail?listener=none");
    }

    // ------------------------------------------------------------------ helpers

    private static String orderBody(String customerId, String productId, int quantity) {
        return "{\"customerId\":\"" + customerId + "\",\"lines\":[{\"productId\":\"" + productId
                + "\",\"quantity\":" + quantity + "}]}";
    }

    private ContractClient.Response labPost(String path) {
        return client.post(path, null, LAB);
    }

    private JsonNode getJson(String path) {
        ContractClient.Response response = client.get(path);
        assertEquals(200, response.status(), "GET " + path + " answered " + response.body());
        return Json.tree(response.body());
    }

    private JsonNode place(String body) {
        ContractClient.Response response = client.post("/api/v1/orders", body, Map.of());
        assertEquals(201, response.status(), "POST /orders answered " + response.body());
        return Json.tree(response.body());
    }

    private JsonNode placeStandardOrder() {
        return place(STANDARD_ORDER);
    }

    private void arm(String listener) {
        ContractClient.Response response = labPost("/lab/fail?listener=" + listener);
        assertEquals(200, response.status(), response.body());
        assertEquals(listener, Json.str(Json.tree(response.body()), "failingListener"));
    }

    private JsonNode redeliverFailed() {
        ContractClient.Response response = labPost("/lab/redeliver-failed");
        assertEquals(200, response.status(), response.body());
        return Json.tree(response.body());
    }

    private JsonNode redeliver(String eventId) {
        ContractClient.Response response = labPost("/lab/redeliver?eventId=" + eventId);
        assertEquals(200, response.status(), response.body());
        return Json.tree(response.body());
    }

    private JsonNode events() {
        return getJson("/lab/events").path("events");
    }

    private JsonNode consistency() {
        return getJson("/lab/consistency");
    }

    private String orderStatus(String orderId) {
        return Json.str(getJson("/api/v1/orders/" + orderId), "status");
    }

    private int countOf(String path, String arrayName) {
        return getJson(path).path(arrayName).size();
    }

    private void assertStock(String productId, int onHand, int reserved, int available) {
        JsonNode stock = getJson("/api/v1/stock/" + productId);
        assertEquals((long) onHand, Json.num(stock, "onHand"), productId + " onHand");
        assertEquals((long) reserved, Json.num(stock, "reserved"), productId + " reserved");
        assertEquals((long) available, Json.num(stock, "available"), productId + " available");
    }

    private void assertError(ContractClient.Response response, int status, String code) {
        assertEquals(status, response.status(), response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals(code, Json.str(body, "error"));
        assertEquals((long) status, Json.num(body, "status"));
        assertEquals(List.of("status", "error", "message"), Json.names(body));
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

    private static void assertAllDelivered(JsonNode events) {
        for (int i = 0; i < events.size(); i++) {
            JsonNode deliveries = events.path(i).path("deliveries");
            assertTrue(deliveries.size() > 0, "event " + i + " has delivery records");
            for (int j = 0; j < deliveries.size(); j++) {
                assertEquals("DELIVERED", Json.str(deliveries.path(j), "status"),
                        "event " + Json.str(events.path(i), "eventId") + " to " + Json.str(deliveries.path(j), "subscriber"));
            }
        }
    }

    private static long ignored(JsonNode consistency, String subscriber) {
        return Json.num(consistency.path("duplicateEventsIgnored"), subscriber);
    }

    private static long totalIgnored(JsonNode consistency) {
        return ignored(consistency, "billing") + ignored(consistency, "fulfilment")
                + ignored(consistency, "inventory") + ignored(consistency, "ordering");
    }

    // ------------------------------------------------------------------ standard order

    @Test
    void standardOrderEndsShippedWithThePinnedNumbers() {
        JsonNode order = placeStandardOrder();
        assertEquals("ORD-000001", Json.str(order, "orderId"));
        assertEquals("SHIPPED", Json.str(order, "status"));
        assertEquals(50000L, Json.num(order, "totalMinor"));

        JsonNode invoice = getJson("/api/v1/invoices/ORD-000001");
        assertEquals("INV-000001", Json.str(invoice, "invoiceId"));
        assertEquals(50000L, Json.num(invoice, "subtotalMinor"));
        assertEquals(9000L, Json.num(invoice, "taxMinor"));
        assertEquals(59000L, Json.num(invoice, "totalMinor"));

        JsonNode shipment = getJson("/api/v1/shipments/ORD-000001");
        assertEquals("SHP-000001", Json.str(shipment, "shipmentId"));
        assertEquals("TRK-000001", Json.str(shipment, "trackingCode"));
        assertEquals("SIMPOST", Json.str(shipment, "carrier"));
        assertEquals("SHIPPED", Json.str(shipment, "status"));

        assertStock("P1", 3, 0, 3);
    }

    @Test
    void standardOrderLeavesThreeEventsInCausalOrderAllDelivered() {
        placeStandardOrder();
        JsonNode events = events();
        assertEquals(3, events.size());

        String[] types = {"OrderConfirmed", "InvoiceIssued", "OrderShipped"};
        for (int i = 0; i < 3; i++) {
            JsonNode event = events.path(i);
            assertEquals(String.format("EVT-%06d", i + 1), Json.str(event, "eventId"));
            assertEquals(types[i], Json.str(event, "type"));
            assertEquals("ORD-000001", Json.str(event, "orderId"));
            assertTrue(Json.str(event, "occurredAt").endsWith("Z"), "occurredAt is a UTC instant");
            assertEquals(4, event.path("deliveries").size(), "every subscriber receives every envelope");
        }
        assertAllDelivered(events);
        // subscribers are sorted by name
        JsonNode first = events.path(0).path("deliveries");
        assertEquals("billing", Json.str(first.path(0), "subscriber"));
        assertEquals("fulfilment", Json.str(first.path(1), "subscriber"));
        assertEquals("inventory", Json.str(first.path(2), "subscriber"));
        assertEquals("ordering", Json.str(first.path(3), "subscriber"));
    }

    @Test
    void standardOrderGivesACleanConsistencyReportWithoutIgnoredEvents() {
        placeStandardOrder();
        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"));
        assertEquals(0, report.path("violations").size());
        assertEquals(1L, Json.num(report, "orders"));
        assertEquals(1L, Json.num(report, "invoices"));
        assertEquals(1L, Json.num(report, "shipments"));
        assertEquals(0L, Json.num(report, "stuckOrders"));
        assertEquals(0L, totalIgnored(report), "a normal flow ignores no event");
    }

    @Test
    void secondOrderContinuesTheSequencesAndTheEventLog() {
        placeStandardOrder();
        JsonNode second = placeStandardOrder();
        assertEquals("ORD-000002", Json.str(second, "orderId"));
        assertEquals("SHIPPED", Json.str(second, "status"));
        assertEquals("INV-000002", Json.str(getJson("/api/v1/invoices/ORD-000002"), "invoiceId"));
        JsonNode shipment = getJson("/api/v1/shipments/ORD-000002");
        assertEquals("SHP-000002", Json.str(shipment, "shipmentId"));
        assertEquals("TRK-000002", Json.str(shipment, "trackingCode"));

        JsonNode events = events();
        assertEquals(6, events.size());
        for (int i = 0; i < 6; i++) {
            assertEquals(String.format("EVT-%06d", i + 1), Json.str(events.path(i), "eventId"));
        }
        assertEquals("ORD-000002", Json.str(events.path(3), "orderId"));
        assertStock("P1", 1, 0, 1);
    }

    @Test
    void rejectedOrdersPublishNoEventAndReserveNothing() {
        ContractClient.Response noStock = client.post("/api/v1/orders", orderBody("C-100", "P2", 2), Map.of());
        assertError(noStock, 422, "insufficient_stock");
        ContractClient.Response badQuantity = client.post("/api/v1/orders", orderBody("C-100", "P1", 0), Map.of());
        assertError(badQuantity, 422, "invalid_quantity");

        assertEquals(0, events().size());
        assertStock("P2", 1, 0, 1);
        assertStock("P1", 5, 0, 5);
        assertEquals(0, countOf("/api/v1/orders", "orders"));
    }

    // ------------------------------------------------------------------ listener failure: billing

    @Test
    void billingListenerFailureLeavesTheOrderConfirmedWithStockReserved() {
        arm("billing");
        JsonNode order = placeStandardOrder();
        assertEquals("CONFIRMED", Json.str(order, "status"));
        assertEquals("CONFIRMED", orderStatus("ORD-000001"));
        assertEquals(0, countOf("/api/v1/invoices", "invoices"));
        assertEquals(0, countOf("/api/v1/shipments", "shipments"));
        assertStock("P1", 5, 2, 3);

        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"), "a stuck order is eventual consistency, not a violation");
        assertEquals(0, report.path("violations").size());
        assertEquals(1L, Json.num(report, "stuckOrders"));
        assertEquals(0L, Json.num(report, "invoices"));
    }

    @Test
    void billingFailureIsRecordedInTheEventLogForThatSubscriberOnly() {
        arm("billing");
        placeStandardOrder();
        JsonNode events = events();
        assertEquals(1, events.size());
        JsonNode event = events.path(0);
        assertEquals("EVT-000001", Json.str(event, "eventId"));
        assertEquals("OrderConfirmed", Json.str(event, "type"));
        assertEquals("FAILED", deliveryStatus(event, "billing"));
        assertEquals("DELIVERED", deliveryStatus(event, "fulfilment"));
        assertEquals("DELIVERED", deliveryStatus(event, "inventory"));
        assertEquals("DELIVERED", deliveryStatus(event, "ordering"));
    }

    @Test
    void billingFailureHealsStepByStepWithRedeliverFailed() {
        // step 1: the failure leaves the order stuck
        arm("billing");
        placeStandardOrder();
        assertEquals("CONFIRMED", orderStatus("ORD-000001"));

        // step 2: disarming alone heals nothing, there is no background retry
        arm("none");
        assertEquals("CONFIRMED", orderStatus("ORD-000001"));
        assertEquals(0, countOf("/api/v1/invoices", "invoices"));
        assertEquals("FAILED", deliveryStatus(events().path(0), "billing"));

        // step 3: redeliver-failed re-sends the missed event to the subscriber that missed it
        JsonNode result = redeliverFailed();
        assertEquals(1L, Json.num(result, "redelivered"));
        assertEquals(0L, Json.num(result, "stillFailing"));

        // step 4: the chain ran to the end (invoice, then shipment, then the commit of the stock)
        assertEquals("SHIPPED", orderStatus("ORD-000001"));
        assertEquals(59000L, Json.num(getJson("/api/v1/invoices/ORD-000001"), "totalMinor"));
        assertEquals("SHP-000001", Json.str(getJson("/api/v1/shipments/ORD-000001"), "shipmentId"));
        assertStock("P1", 3, 0, 3);
        JsonNode events = events();
        assertEquals(3, events.size());
        assertAllDelivered(events);
        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"));
        assertEquals(0L, Json.num(report, "stuckOrders"));
    }

    @Test
    void redeliverFailedWhileTheListenerIsStillArmedChangesNothing() {
        arm("billing");
        placeStandardOrder();

        JsonNode result = redeliverFailed();
        assertEquals(1L, Json.num(result, "stillFailing"));
        assertEquals("CONFIRMED", orderStatus("ORD-000001"));
        assertEquals(0, countOf("/api/v1/invoices", "invoices"));
        assertEquals("FAILED", deliveryStatus(events().path(0), "billing"));
        assertStock("P1", 5, 2, 3);
    }

    // ------------------------------------------------------------------ listener failure: fulfilment

    @Test
    void fulfilmentListenerFailureLeavesTheOrderInvoicedWithoutAShipment() {
        arm("fulfilment");
        JsonNode order = placeStandardOrder();
        assertEquals("INVOICED", Json.str(order, "status"));
        assertEquals(59000L, Json.num(getJson("/api/v1/invoices/ORD-000001"), "totalMinor"));
        assertError(client.get("/api/v1/shipments/ORD-000001"), 404, "shipment_not_found");
        assertStock("P1", 5, 2, 3);

        JsonNode events = events();
        assertEquals(2, events.size());
        assertEquals("InvoiceIssued", Json.str(events.path(1), "type"));
        assertEquals("FAILED", deliveryStatus(events.path(0), "fulfilment"));
        assertEquals("FAILED", deliveryStatus(events.path(1), "fulfilment"));
        assertEquals("DELIVERED", deliveryStatus(events.path(1), "billing"));
        assertEquals("DELIVERED", deliveryStatus(events.path(1), "ordering"));

        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"));
        assertEquals(1L, Json.num(report, "stuckOrders"));
        assertEquals(1L, Json.num(report, "invoices"));
        assertEquals(0L, Json.num(report, "shipments"));
    }

    @Test
    void fulfilmentFailureHealsInEventOrderBecauseTheLinesAreRememberedFromTheFirstEvent() {
        arm("fulfilment");
        placeStandardOrder();
        arm("none");

        JsonNode result = redeliverFailed();
        assertEquals(2L, Json.num(result, "redelivered"));
        assertEquals(0L, Json.num(result, "stillFailing"));

        assertEquals("SHIPPED", orderStatus("ORD-000001"));
        assertEquals("SHP-000001", Json.str(getJson("/api/v1/shipments/ORD-000001"), "shipmentId"));
        assertStock("P1", 3, 0, 3);
        assertEquals(1, countOf("/api/v1/invoices", "invoices"));
        assertEquals(3, events().size());
        assertAllDelivered(events());
        assertTrue(Json.bool(consistency(), "consistent"));
    }

    @Test
    void cancelOfAnInvoicedOrderIsRejectedAndKeepsTheReservation() {
        arm("fulfilment");
        placeStandardOrder();
        assertEquals("INVOICED", orderStatus("ORD-000001"));

        assertError(client.post("/api/v1/orders/ORD-000001/cancel", null, Map.of()), 409, "invalid_transition");
        assertEquals("INVOICED", orderStatus("ORD-000001"));
        assertStock("P1", 5, 2, 3);
    }

    // ------------------------------------------------------------------ listener failure: inventory

    @Test
    void inventoryListenerFailureLeavesTheStockReservedAndTheReportNamesViolations() {
        arm("inventory");
        JsonNode order = placeStandardOrder();
        assertEquals("SHIPPED", Json.str(order, "status"));
        assertEquals(1, countOf("/api/v1/invoices", "invoices"));
        assertEquals(1, countOf("/api/v1/shipments", "shipments"));
        // the shipment was never committed to the stock: known defect 4 of the brief
        assertStock("P1", 5, 2, 3);

        JsonNode report = consistency();
        assertFalse(Json.bool(report, "consistent"));
        assertTrue(report.path("violations").size() >= 1, "violations: " + report.path("violations"));
        assertEquals("FAILED", deliveryStatus(events().path(2), "inventory"));
    }

    @Test
    void inventoryFailureHealsAndRestoresTheStockInvariant() {
        arm("inventory");
        placeStandardOrder();
        arm("none");

        JsonNode result = redeliverFailed();
        assertEquals(3L, Json.num(result, "redelivered"), "inventory missed all three events");
        assertEquals(0L, Json.num(result, "stillFailing"));

        assertStock("P1", 3, 0, 3);
        assertEquals("SHIPPED", orderStatus("ORD-000001"));
        assertAllDelivered(events());
        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"));
        assertEquals(0, report.path("violations").size());
    }

    // ------------------------------------------------------------------ listener failure: ordering

    @Test
    void orderingListenerFailureLeavesTheOrderConfirmedWhileInvoiceAndShipmentExist() {
        arm("ordering");
        JsonNode order = placeStandardOrder();
        assertEquals("CONFIRMED", Json.str(order, "status"));
        assertEquals("CONFIRMED", orderStatus("ORD-000001"));
        assertEquals(1, countOf("/api/v1/invoices", "invoices"));
        assertEquals(1, countOf("/api/v1/shipments", "shipments"));
        // the other modules did their part: the stock was committed
        assertStock("P1", 3, 0, 3);

        JsonNode report = consistency();
        assertFalse(Json.bool(report, "consistent"));
        assertTrue(report.path("violations").size() >= 1, "violations: " + report.path("violations"));
        assertEquals("FAILED", deliveryStatus(events().path(1), "ordering"));
    }

    @Test
    void orderingFailureHealsInEventOrderThroughInvoicedToShipped() {
        arm("ordering");
        placeStandardOrder();
        arm("none");

        JsonNode result = redeliverFailed();
        assertEquals(3L, Json.num(result, "redelivered"));
        assertEquals(0L, Json.num(result, "stillFailing"));

        assertEquals("SHIPPED", orderStatus("ORD-000001"));
        assertStock("P1", 3, 0, 3);
        assertAllDelivered(events());
        assertTrue(Json.bool(consistency(), "consistent"));
    }

    // ------------------------------------------------------------------ duplicate events

    @Test
    void orderConfirmedRedeliveredTwiceKeepsOneInvoiceAndGrowsTheCounters() {
        placeStandardOrder();
        long before = totalIgnored(consistency());

        for (int i = 0; i < 2; i++) {
            JsonNode result = redeliver("EVT-000001");
            assertEquals("EVT-000001", Json.str(result, "eventId"));
            assertTrue(Json.num(result, "deliveries") >= 1L, "deliveries: " + result);
        }

        assertEquals(1, countOf("/api/v1/invoices", "invoices"));
        assertEquals(1, countOf("/api/v1/shipments", "shipments"));
        assertEquals("SHIPPED", orderStatus("ORD-000001"));
        assertStock("P1", 3, 0, 3);
        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"));
        assertEquals(1L, Json.num(report, "invoices"));
        assertTrue(ignored(report, "billing") >= 2L, "billing ignored both duplicates: " + report.path("duplicateEventsIgnored"));
        assertTrue(totalIgnored(report) > before);
    }

    @Test
    void redeliveringTheWholeLogChangesNothingButTheIgnoredCounters() {
        placeStandardOrder();
        long before = totalIgnored(consistency());
        JsonNode events = events();
        for (int i = 0; i < events.size(); i++) {
            redeliver(Json.str(events.path(i), "eventId"));
        }

        assertEquals(1, countOf("/api/v1/invoices", "invoices"));
        assertEquals(1, countOf("/api/v1/shipments", "shipments"));
        assertEquals("SHIPPED", orderStatus("ORD-000001"));
        assertStock("P1", 3, 0, 3);
        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"));
        assertTrue(totalIgnored(report) > before);
        assertTrue(ignored(report, "billing") > 0L, "duplicate OrderConfirmed");
        assertTrue(ignored(report, "inventory") > 0L, "duplicate OrderShipped");
        assertTrue(ignored(report, "ordering") > 0L, "InvoiceIssued and OrderShipped after SHIPPED");
    }

    @Test
    void redeliverRejectsAnUnknownAndAMalformedEventId() {
        placeStandardOrder();
        assertError(labPost("/lab/redeliver?eventId=EVT-999999"), 404, "event_not_found");
        assertError(labPost("/lab/redeliver?eventId=not-an-event"), 400, "invalid_request");
    }

    // ------------------------------------------------------------------ cancellation with late events

    @Test
    void cancelWhileBillingIsDownReleasesTheStockAndLeavesNoInvoice() {
        arm("billing");
        placeStandardOrder();

        ContractClient.Response cancel = client.post("/api/v1/orders/ORD-000001/cancel", null, Map.of());
        assertEquals(200, cancel.status(), cancel.body());
        assertEquals("CANCELLED", Json.str(Json.tree(cancel.body()), "status"));
        assertStock("P1", 5, 0, 5);
        assertEquals(0, countOf("/api/v1/invoices", "invoices"));
        assertEquals(0, countOf("/api/v1/shipments", "shipments"));

        JsonNode events = events();
        assertEquals(2, events.size());
        assertEquals("OrderCancelled", Json.str(events.path(1), "type"));
        assertEquals("FAILED", deliveryStatus(events.path(1), "billing"));
        assertEquals("DELIVERED", deliveryStatus(events.path(1), "inventory"));
        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"));
        assertEquals(0L, Json.num(report, "stuckOrders"));
    }

    @Test
    void lateOrderConfirmedAfterTheCancelIsIgnoredAndCreatesNoInvoiceNorShipment() {
        arm("billing");
        placeStandardOrder();
        client.post("/api/v1/orders/ORD-000001/cancel", null, Map.of());
        arm("none");
        long before = totalIgnored(consistency());

        // billing missed BOTH events while it was armed. The cancel reaches it first, then the late OrderConfirmed:
        // redelivering in log order would give billing the OrderConfirmed before it knows about the cancel.
        redeliver("EVT-000002");
        redeliver("EVT-000001");

        assertEquals("CANCELLED", orderStatus("ORD-000001"));
        assertEquals(0, countOf("/api/v1/invoices", "invoices"));
        assertEquals(0, countOf("/api/v1/shipments", "shipments"));
        assertStock("P1", 5, 0, 5);
        JsonNode report = consistency();
        assertTrue(Json.bool(report, "consistent"));
        assertTrue(totalIgnored(report) > before, "the late events were ignored and counted");
        assertEquals(2, events().size(), "no new event was published by the late deliveries");
    }

    /**
     * HAZARD (known defect 18), the counterpart of the safe-order test above: redelivery is not causally ordered.
     * {@code redeliver-failed} replays in event order per subscriber, so billing (which missed both events) handles the
     * OrderConfirmed BEFORE it learns of the cancellation and issues an invoice for a CANCELLED order. The consistency
     * report must detect it. This test pins a flaw; it documents behaviour that a real system must not have.
     */
    @Test
    void redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt() {
        arm("billing");
        placeStandardOrder();
        ContractClient.Response cancel = client.post("/api/v1/orders/ORD-000001/cancel", null, Map.of());
        assertEquals(200, cancel.status(), cancel.body());
        arm("none");

        JsonNode result = redeliverFailed();
        assertEquals(2L, Json.num(result, "redelivered"), "billing missed OrderConfirmed and OrderCancelled");
        assertEquals(0L, Json.num(result, "stillFailing"));

        assertEquals("CANCELLED", orderStatus("ORD-000001"));
        assertEquals(1, countOf("/api/v1/invoices", "invoices"), "an invoice exists for the cancelled order");
        assertEquals("ORD-000001", Json.str(getJson("/api/v1/invoices/ORD-000001"), "orderId"));
        assertEquals(0, countOf("/api/v1/shipments", "shipments"), "fulfilment knew about the cancel and shipped nothing");
        assertStock("P1", 5, 0, 5);

        JsonNode report = consistency();
        assertFalse(Json.bool(report, "consistent"), "the report must flag the invoice of a cancelled order");
        JsonNode violations = report.path("violations");
        assertTrue(violations.size() >= 1, "violations: " + violations);
        assertTrue(violations.toString().contains("ORD-000001"), "a violation names the order: " + violations);
    }

    // ------------------------------------------------------------------ the failure switch

    @Test
    void failureIsStickyAcrossOrdersUntilNoneIsSet() {
        arm("billing");
        assertEquals("CONFIRMED", Json.str(place(orderBody("C-100", "P1", 2)), "status"));
        assertEquals("CONFIRMED", Json.str(place(orderBody("C-200", "P1", 2)), "status"));
        assertEquals("billing", Json.str(getJson("/lab/info"), "failingListener"));
        assertStock("P1", 5, 4, 1);
        assertEquals(2L, Json.num(consistency(), "stuckOrders"));

        arm("none");
        assertEquals("none", Json.str(getJson("/lab/info"), "failingListener"));
        assertEquals("SHIPPED", Json.str(place(orderBody("C-300", "P1", 1)), "status"));
        // the two stuck orders stay stuck: nothing retries on its own
        assertEquals("CONFIRMED", orderStatus("ORD-000001"));
        assertEquals("CONFIRMED", orderStatus("ORD-000002"));
        assertEquals("SHIPPED", orderStatus("ORD-000003"));
        assertTrue(Json.bool(consistency(), "consistent"));
    }

    @Test
    void failWithAnUnknownListenerIsRejectedAndKeepsTheCurrentSwitch() {
        arm("ordering");
        assertError(labPost("/lab/fail?listener=nope"), 400, "invalid_request");
        assertEquals("ordering", Json.str(getJson("/lab/info"), "failingListener"));
    }

    @Test
    void resetClearsTheLogTheSwitchTheProcessedSetsAndTheSequences() {
        arm("fulfilment");
        placeStandardOrder();
        assertEquals(2, events().size());

        ContractClient.Response reset = labPost("/lab/reset");
        assertEquals(200, reset.status());
        assertEquals("reset", Json.str(Json.tree(reset.body()), "status"));
        assertEquals(0, events().size());
        assertEquals("none", Json.str(getJson("/lab/info"), "failingListener"));
        assertEquals(0, countOf("/api/v1/orders", "orders"));
        assertEquals(0, countOf("/api/v1/invoices", "invoices"));
        assertStock("P1", 5, 0, 5);
        assertStock("P2", 1, 0, 1);

        // if the processed-event sets had survived the reset, billing would ignore the new EVT-000001 as a duplicate
        JsonNode order = placeStandardOrder();
        assertEquals("ORD-000001", Json.str(order, "orderId"));
        assertEquals("SHIPPED", Json.str(order, "status"));
        assertEquals("INV-000001", Json.str(getJson("/api/v1/invoices/ORD-000001"), "invoiceId"));
        assertEquals("EVT-000001", Json.str(events().path(0), "eventId"));
        assertEquals(0L, totalIgnored(consistency()));
    }

    // ------------------------------------------------------------------ lab guard

    @Test
    void labPostNeedsTheLabHeaderAndLabGetDoesNot() {
        assertError(client.post("/lab/reset", null, Map.of()), 400, "lab_header_required");
        assertError(client.post("/lab/fail?listener=none", null, Map.of("X-OrderTown-Lab", "0")), 400, "lab_header_required");
        assertError(client.post("/lab/redeliver-failed", null, Map.of()), 400, "lab_header_required");

        JsonNode info = getJson("/lab/info");
        assertEquals("modular", Json.str(info, "application"));
        assertEquals("in-process", Json.str(info, "fulfilmentMode"));
        assertEquals("none", Json.str(info, "failingListener"));
        assertTrue(Json.bool(info, "labEnabled"));
    }

    @Test
    @Timeout(30)
    void labRequestWithAForeignHostHeaderIsForbidden() throws IOException {
        String foreign = rawGet("/lab/info", "evil.example:" + port);
        assertTrue(foreign.startsWith("HTTP/1.1 403"), foreign);
        assertTrue(foreign.contains("forbidden_host"), foreign);

        String localhost = rawGet("/lab/info", "localhost:" + port);
        assertTrue(localhost.startsWith("HTTP/1.1 200"), localhost);
        String loopback = rawGet("/lab/info", "127.0.0.1:" + port);
        assertTrue(loopback.startsWith("HTTP/1.1 200"), loopback);
    }

    /**
     * Sends one raw GET with the given Host header over a plain socket: java.net.http does not allow a caller to
     * override the Host header, and the lab guard must be shown to reject a foreign one. Bounded by a socket timeout.
     */
    private String rawGet(String path, String hostHeader) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 5000);
            socket.setSoTimeout(5000);
            String request = "GET " + path + " HTTP/1.1\r\nHost: " + hostHeader + "\r\nConnection: close\r\n\r\n";
            socket.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
            socket.getOutputStream().flush();
            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
