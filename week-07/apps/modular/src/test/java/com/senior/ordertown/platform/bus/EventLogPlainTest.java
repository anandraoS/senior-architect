package com.senior.ordertown.platform.bus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.InvoiceIssued;

/**
 * Plain test (no Spring context) of the bounded {@link EventLog}. GENERATED / NOT EXECUTED.
 */
class EventLogPlainTest {

    private static EventEnvelope envelope(int n) {
        return new EventEnvelope(String.format("EVT-%06d", n), Instant.EPOCH, new InvoiceIssued("ORD-000001", "INV-000001", 1L));
    }

    @Test
    void keepsAtMostTheLast1000EventsOldestFirst() {
        EventLog log = new EventLog();
        for (int i = 1; i <= 1005; i++) {
            log.append(envelope(i));
        }
        assertEquals(1000, EventLog.MAX_EVENTS);
        assertEquals(1000, log.size());
        List<EventLog.Entry> entries = log.snapshot();
        assertEquals(1000, entries.size());
        assertEquals("EVT-000006", entries.get(0).envelope().eventId());
        assertEquals("EVT-001005", entries.get(999).envelope().eventId());
        assertTrue(log.findEnvelope("EVT-000001").isEmpty());
        assertTrue(log.findEnvelope("EVT-000006").isPresent());
    }

    @Test
    void keepsTheLatestDeliveryPerSubscriberInDeliveryOrder() {
        EventLog log = new EventLog();
        log.append(envelope(1));
        log.record("EVT-000001", Delivery.failed("billing", "IllegalStateException"));
        log.record("EVT-000001", Delivery.delivered("fulfilment"));
        log.record("EVT-000001", Delivery.delivered("billing"));
        List<Delivery> deliveries = log.snapshot().get(0).deliveries();
        assertEquals(2, deliveries.size());
        assertEquals("billing", deliveries.get(0).subscriber());
        assertEquals(Delivery.Status.DELIVERED, deliveries.get(0).status());
        assertEquals("fulfilment", deliveries.get(1).subscriber());
        assertTrue(deliveries.get(0).error() == null);
    }

    @Test
    void recordingForAnUnknownOrDroppedEventIsIgnored() {
        EventLog log = new EventLog();
        log.record("EVT-000042", Delivery.delivered("billing"));
        assertEquals(0, log.size());
        assertTrue(log.snapshot().isEmpty());
        assertTrue(log.findEnvelope("EVT-000042").isEmpty());
    }

    @Test
    void snapshotIsDetachedAndClearEmptiesTheLog() {
        EventLog log = new EventLog();
        log.append(envelope(1));
        List<EventLog.Entry> before = log.snapshot();
        log.record("EVT-000001", Delivery.delivered("billing"));
        assertTrue(before.get(0).deliveries().isEmpty());
        assertEquals(1, log.snapshot().get(0).deliveries().size());
        log.clear();
        assertEquals(0, log.size());
        assertEquals(1, before.size());
    }
}
