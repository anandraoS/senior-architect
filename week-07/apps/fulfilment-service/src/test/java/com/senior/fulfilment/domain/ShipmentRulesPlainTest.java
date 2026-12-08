package com.senior.fulfilment.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.fulfilment.domain.ShipmentRules.Decision;
import com.senior.fulfilment.domain.ShipmentRules.Verdict;

/** Plain test (no Spring) of the pure shipment rules: ids, validation order, tracking code, idempotency decision. */
class ShipmentRulesPlainTest {

    private static final String ORDER = "ORD-000001";

    private static Shipment.Line line(String productId, int quantity) {
        return new Shipment.Line(productId, quantity);
    }

    @Test
    void shipmentIdsAreSixDigitsPaddedAndTrackingCodeReusesThem() {
        assertEquals("SHP-000001", ShipmentRules.shipmentId(1));
        assertEquals("SHP-123456", ShipmentRules.shipmentId(123456));
        assertEquals("SHP-999999", ShipmentRules.shipmentId(999_999));
        assertEquals("TRK-000001", ShipmentRules.trackingCode("SHP-000001"));
        assertEquals("TRK-123456", ShipmentRules.trackingCode("SHP-123456"));
    }

    @Test
    void sequenceOutsideOneToSixNinesAndForeignShipmentIdsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> ShipmentRules.shipmentId(0));
        assertThrows(IllegalArgumentException.class, () -> ShipmentRules.shipmentId(-5));
        assertThrows(IllegalArgumentException.class, () -> ShipmentRules.shipmentId(1_000_000));
        assertThrows(IllegalArgumentException.class, () -> ShipmentRules.trackingCode("ORD-000001"));
        assertThrows(IllegalArgumentException.class, () -> ShipmentRules.trackingCode("SHP-1"));
        assertThrows(IllegalArgumentException.class, () -> ShipmentRules.trackingCode(null));
    }

    @Test
    void orderIdAndProductIdFormatsAreExact() {
        assertTrue(ShipmentRules.isOrderId("ORD-000001"));
        assertFalse(ShipmentRules.isOrderId("ORD-00001"));
        assertFalse(ShipmentRules.isOrderId("ORD-0000011"));
        assertFalse(ShipmentRules.isOrderId("ord-000001"));
        assertFalse(ShipmentRules.isOrderId("ORD-000001\n"));
        assertFalse(ShipmentRules.isOrderId(null));
        assertTrue(ShipmentRules.isProductId("P1"));
        assertTrue(ShipmentRules.isProductId("a-B-9"));
        assertTrue(ShipmentRules.isProductId("x".repeat(32)));
        assertFalse(ShipmentRules.isProductId("x".repeat(33)));
        assertFalse(ShipmentRules.isProductId(""));
        assertFalse(ShipmentRules.isProductId("P 1"));
        assertFalse(ShipmentRules.isProductId(null));
    }

    @Test
    void aStandardRequestIsValid() {
        assertEquals(Verdict.OK, ShipmentRules.validate(ORDER, List.of(line("P1", 2))));
        assertEquals(Verdict.OK, ShipmentRules.validate(ORDER, List.of(line("P1", 1), line("P2", 100))));
    }

    @Test
    void malformedIdsAreInvalidRequestAndWinOverBadLines() {
        assertEquals(Verdict.INVALID_REQUEST, ShipmentRules.validate("ORD-1", List.of(line("P1", 1))));
        assertEquals(Verdict.INVALID_REQUEST, ShipmentRules.validate(null, List.of(line("P1", 1))));
        assertEquals(Verdict.INVALID_REQUEST, ShipmentRules.validate(ORDER, null));
        assertEquals(Verdict.INVALID_REQUEST, ShipmentRules.validate(ORDER, List.of(line("bad id", 1))));
        // the id shape is checked before the line content, so a bad id with a bad quantity is still invalid_request
        assertEquals(Verdict.INVALID_REQUEST, ShipmentRules.validate(ORDER, List.of(line("bad id", 0))));
    }

    @Test
    void zeroOrMoreThanFiveLinesAreInvalidLines() {
        assertEquals(Verdict.INVALID_LINES, ShipmentRules.validate(ORDER, List.of()));
        List<Shipment.Line> five = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            five.add(line("P" + i, 1));
        }
        assertEquals(Verdict.OK, ShipmentRules.validate(ORDER, five));
        five.add(line("P6", 1));
        assertEquals(Verdict.INVALID_LINES, ShipmentRules.validate(ORDER, five));
    }

    @Test
    void aRepeatedProductIsInvalidLines() {
        assertEquals(Verdict.INVALID_LINES, ShipmentRules.validate(ORDER, List.of(line("P1", 1), line("P1", 2))));
    }

    @Test
    void quantityOutsideOneToHundredIsInvalidLinesAndTheBoundsAreAccepted() {
        assertEquals(Verdict.INVALID_LINES, ShipmentRules.validate(ORDER, List.of(line("P1", 0))));
        assertEquals(Verdict.INVALID_LINES, ShipmentRules.validate(ORDER, List.of(line("P1", -1))));
        assertEquals(Verdict.INVALID_LINES, ShipmentRules.validate(ORDER, List.of(line("P1", 101))));
        assertEquals(Verdict.OK, ShipmentRules.validate(ORDER, List.of(line("P1", 1))));
        assertEquals(Verdict.OK, ShipmentRules.validate(ORDER, List.of(line("P1", 100))));
    }

    @Test
    void newShipmentCarriesTheFixedCarrierStatusAndDerivedTrackingCode() {
        Shipment shipment = ShipmentRules.newShipment(7, ORDER, List.of(line("P1", 2)));
        assertEquals("SHP-000007", shipment.shipmentId());
        assertEquals(ORDER, shipment.orderId());
        assertEquals("SIMPOST", shipment.carrier());
        assertEquals("TRK-000007", shipment.trackingCode());
        assertEquals("SHIPPED", shipment.status());
        assertEquals(List.of(line("P1", 2)), shipment.lines());
    }

    @Test
    void noExistingShipmentMeansCreate() {
        assertEquals(Decision.CREATE, ShipmentRules.decide(null, List.of(line("P1", 2))));
    }

    @Test
    void sameLinesAreAReplayEvenInAnotherOrder() {
        Shipment existing = ShipmentRules.newShipment(1, ORDER, List.of(line("P1", 2), line("P2", 1)));
        assertEquals(Decision.REPLAY, ShipmentRules.decide(existing, List.of(line("P1", 2), line("P2", 1))));
        assertEquals(Decision.REPLAY, ShipmentRules.decide(existing, List.of(line("P2", 1), line("P1", 2))));
    }

    @Test
    void differentQuantityProductOrLineCountIsAConflict() {
        Shipment existing = ShipmentRules.newShipment(1, ORDER, List.of(line("P1", 2)));
        assertEquals(Decision.CONFLICT, ShipmentRules.decide(existing, List.of(line("P1", 3))));
        assertEquals(Decision.CONFLICT, ShipmentRules.decide(existing, List.of(line("P2", 2))));
        assertEquals(Decision.CONFLICT, ShipmentRules.decide(existing, List.of(line("P1", 2), line("P2", 1))));
        assertEquals(Decision.CONFLICT, ShipmentRules.decide(existing, List.of()));
    }
}
