package com.senior.ordertown.fulfilment.internal.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.fulfilment.FulfilmentApi;
import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Plain unit tests (no Spring context) of the shipment controller against a hand-written {@link FulfilmentApi}. The
 * controller returns the framework's response entity; the tests read it through {@code var} so that this file needs no
 * framework import.
 */
class ShipmentControllerPlainTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private static final ShipmentView FIRST =
            new ShipmentView("SHP-000001", "ORD-000001", "SIMPOST", "TRK-000001", "SHIPPED", "2026-01-15T10:00:00Z");
    private static final ShipmentView SECOND =
            new ShipmentView("SHP-000002", "ORD-000002", "SIMPOST", "TRK-000002", "SHIPPED", "2026-01-15T10:00:01Z");

    /** Hand-written fake of the module API. */
    private static final class FakeFulfilment implements FulfilmentApi {
        private final List<ShipmentView> shipments;

        FakeFulfilment(ShipmentView... shipments) {
            this.shipments = List.of(shipments);
        }

        @Override
        public Optional<ShipmentView> findByOrder(String orderId) {
            return shipments.stream().filter(s -> s.orderId().equals(orderId)).findFirst();
        }

        @Override
        public List<ShipmentView> list() {
            return shipments;
        }

        @Override
        public long duplicateEventsIgnored() {
            return 0;
        }
    }

    @Test
    void listAnswers200WithAShipmentsArray() throws Exception {
        var response = new ShipmentController(new FakeFulfilment(FIRST, SECOND)).list();

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getHeaders().getFirst("Content-Type").startsWith("application/json"));
        JsonNode root = MAPPER.readTree(response.getBody());
        assertEquals(2, root.get("shipments").size());
        assertEquals("SHP-000002", root.get("shipments").get(1).get("shipmentId").stringValue());
    }

    @Test
    void emptyListAnswersAnEmptyArray() throws Exception {
        var response = new ShipmentController(new FakeFulfilment()).list();

        JsonNode root = MAPPER.readTree(response.getBody());
        assertTrue(root.get("shipments").isArray());
        assertEquals(0, root.get("shipments").size());
    }

    @Test
    void getAnswersTheShipmentWithTheContractFieldOrder() throws Exception {
        var response = new ShipmentController(new FakeFulfilment(FIRST)).get("ORD-000001");

        assertEquals(200, response.getStatusCode().value());
        JsonNode root = MAPPER.readTree(response.getBody());
        List<String> names = new ArrayList<>();
        for (String name : root.propertyNames()) {
            names.add(name);
        }
        assertEquals(List.of("shipmentId", "orderId", "carrier", "trackingCode", "status", "shippedAt"), names);
        assertEquals("SIMPOST", root.get("carrier").stringValue());
    }

    @Test
    void getOfAnOrderWithoutShipmentIsNotFound() {
        ShipmentController controller = new ShipmentController(new FakeFulfilment(FIRST));

        DomainException e = assertThrows(DomainException.class, () -> controller.get("ORD-000009"));
        assertEquals(ErrorKind.NOT_FOUND, e.kind());
        assertEquals("shipment_not_found", e.code());
    }

    @Test
    void notFoundMessageDoesNotEchoTheRequestedId() {
        ShipmentController controller = new ShipmentController(new FakeFulfilment());

        DomainException e = assertThrows(DomainException.class, () -> controller.get("<script>alert(1)</script>"));
        assertFalse(e.getMessage().contains("script"));
    }
}
