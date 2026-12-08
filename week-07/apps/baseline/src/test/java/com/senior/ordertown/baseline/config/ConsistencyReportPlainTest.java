package com.senior.ordertown.baseline.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.TangleFixture;
import com.senior.ordertown.baseline.model.InvoiceRecord;
import com.senior.ordertown.baseline.model.ShipmentRecord;

/**
 * Plain test (no Spring context) of {@link ConsistencyReport}, built inside the hand-wired {@link TangleFixture} (the
 * report reads four areas' repositories, so there is nothing smaller to build).
 */
class ConsistencyReportPlainTest {

    private final TangleFixture world = new TangleFixture();

    @SuppressWarnings("unchecked")
    private static List<String> violations(Map<String, Object> report) {
        return (List<String>) report.get("violations");
    }

    @Test
    void aFreshWorldAndAStandardOrderAreConsistentWithTheContractShape() {
        Map<String, Object> fresh = world.consistencyReport.build();
        assertEquals(Boolean.TRUE, fresh.get("consistent"));
        assertTrue(violations(fresh).isEmpty());
        assertEquals(0, fresh.get("stuckOrders"));
        assertEquals(List.of("consistent", "violations", "products", "orders", "invoices", "shipments", "stuckOrders",
                "duplicateEventsIgnored"), new ArrayList<>(fresh.keySet()));
        @SuppressWarnings("unchecked")
        Map<String, Object> duplicates = (Map<String, Object>) fresh.get("duplicateEventsIgnored");
        assertEquals(List.of("billing", "fulfilment", "inventory", "ordering"), new ArrayList<>(duplicates.keySet()));
        assertEquals(0, duplicates.get("billing") );

        world.orderService.place("C-100", TangleFixture.lines("P1", 2));

        Map<String, Object> after = world.consistencyReport.build();
        assertEquals(Boolean.TRUE, after.get("consistent"));
        assertEquals(1, after.get("orders"));
        assertEquals(1, after.get("invoices"));
        assertEquals(1, after.get("shipments"));
        assertEquals(0, after.get("stuckOrders"));
    }

    @Test
    void aHalfAppliedOrderIsStuckButNotAViolation() {
        world.failures.arm(FailureSwitch.BILLING);
        assertThrows(ApiException.class, () -> world.orderService.place("C-100", TangleFixture.lines("P1", 2)));

        Map<String, Object> report = world.consistencyReport.build();

        assertEquals(Boolean.TRUE, report.get("consistent"));
        assertEquals(1, report.get("stuckOrders"));
        assertEquals(1, report.get("orders"));
        assertEquals(0, report.get("invoices"));
    }

    @Test
    void aCancelledOrderWithAnInvoiceOrAShipmentIsAViolationButACleanCancelIsNot() {
        world.failures.arm(FailureSwitch.BILLING);
        assertThrows(ApiException.class, () -> world.orderService.place("C-100", TangleFixture.lines("P1", 2)));
        world.failures.arm(FailureSwitch.NONE);
        world.orderService.cancel("ORD-000001");
        assertEquals(Boolean.TRUE, world.consistencyReport.build().get("consistent"));

        // BASELINE FLAW used on purpose: the shared records let a test fabricate what a late event would have done
        world.invoiceRepository.save(new InvoiceRecord("INV-000001", "ORD-000001", 50000L, 9000L, 59000L, "INR",
                "2026-01-15T10:00:00Z"));
        world.shipmentRepository.save(new ShipmentRecord("SHP-000001", "ORD-000001", "SIMPOST", "TRK-000001", "SHIPPED",
                "2026-01-15T10:00:00Z"));

        Map<String, Object> report = world.consistencyReport.build();
        assertEquals(Boolean.FALSE, report.get("consistent"));
        assertTrue(violations(report).contains("ORD-000001: CANCELLED but has an invoice"), violations(report).toString());
        assertTrue(violations(report).contains("ORD-000001: CANCELLED but has a shipment"), violations(report).toString());
    }

    @Test
    void corruptedSharedRecordsAreReportedAsViolations() {
        world.orderService.place("C-100", TangleFixture.lines("P1", 2));
        // BASELINE FLAW used on purpose: any holder of the live record can corrupt it
        world.inventoryRepository.find("P1").setReserved(4);
        world.inventoryRepository.find("P2").setOnHand(-1);

        Map<String, Object> report = world.consistencyReport.build();

        assertEquals(Boolean.FALSE, report.get("consistent"));
        assertFalse(violations(report).isEmpty());
        boolean mentionsP1 = false;
        boolean mentionsNegative = false;
        for (String text : violations(report)) {
            mentionsP1 |= text.startsWith("P1:") && text.contains("reserved");
            mentionsNegative |= text.startsWith("P2:") && text.contains("negative");
        }
        assertTrue(mentionsP1, violations(report).toString());
        assertTrue(mentionsNegative, violations(report).toString());
    }
}
