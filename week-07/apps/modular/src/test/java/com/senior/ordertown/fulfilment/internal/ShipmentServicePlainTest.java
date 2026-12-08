package com.senior.ordertown.fulfilment.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentView;

/**
 * Plain unit tests (no Spring) of {@link ShipmentService}: a port receipt becomes the module's own view, stamped by the
 * injected clock.
 */
class ShipmentServicePlainTest {

    private final InMemoryShipmentStore store = new InMemoryShipmentStore();
    private final ShipmentService service =
            new ShipmentService(store, Clock.fixed(Instant.parse("2026-01-15T10:00:00.999Z"), ZoneOffset.UTC));

    private static ShipmentReceipt receipt(int n, String orderId) {
        String digits = String.format("%06d", n);
        return new ShipmentReceipt("SHP-" + digits, orderId, "SIMPOST", "TRK-" + digits, "SHIPPED");
    }

    @Test
    void recordCopiesTheReceiptAndStampsTheClockTruncatedToSeconds() {
        ShipmentView view = service.record(receipt(1, "ORD-000001"));

        assertEquals("SHP-000001", view.shipmentId());
        assertEquals("ORD-000001", view.orderId());
        assertEquals("SIMPOST", view.carrier());
        assertEquals("TRK-000001", view.trackingCode());
        assertEquals("SHIPPED", view.status());
        assertEquals("2026-01-15T10:00:00Z", view.shippedAt());
    }

    @Test
    void recordedViewIsFoundByOrder() {
        ShipmentView view = service.record(receipt(1, "ORD-000001"));
        assertEquals(view, service.findByOrder("ORD-000001").orElseThrow());
    }

    @Test
    void unknownOrderHasNoShipmentAndTheListStartsEmpty() {
        assertTrue(service.findByOrder("ORD-000001").isEmpty());
        assertTrue(service.list().isEmpty());
    }

    @Test
    void listAndCounterDelegateToTheStore() {
        service.record(receipt(2, "ORD-000002"));
        service.record(receipt(1, "ORD-000001"));
        store.countIgnored();

        assertEquals("SHP-000001", service.list().get(0).shipmentId());
        assertEquals(2, service.list().size());
        assertEquals(1, service.duplicateEventsIgnored());
    }
}
