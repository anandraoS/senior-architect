package com.senior.ordertown.ordering.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.ordertown.shared.DomainEvent;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit test (no Spring) of {@link OrderSubscriber}: forward transitions, ignored invalid transitions (counted),
 * idempotence by event id, and reset.
 */
class OrderSubscriberPlainTest {

    private static final String ORDER = "ORD-000001";
    private static final List<StockLine> LINES = List.of(new StockLine("P1", 2));

    private InMemoryOrderStore store;
    private OrderSubscriber subscriber;

    @BeforeEach
    void setUp() {
        store = new InMemoryOrderStore();
        store.add(Order.confirmed(ORDER, "C-100", List.of(Order.line("P1", 2, 25_000L)), "2026-01-01T00:00:00Z"));
        subscriber = new OrderSubscriber(store);
    }

    private static EventEnvelope envelope(String eventId, DomainEvent payload) {
        return new EventEnvelope(eventId, Instant.parse("2026-01-01T00:00:00Z"), payload);
    }

    private static InvoiceIssued invoiced() {
        return new InvoiceIssued(ORDER, "INV-000001", 59_000L);
    }

    private static OrderShipped shipped() {
        return new OrderShipped(ORDER, "SHP-000001", "TRK-000001", LINES);
    }

    private String status() {
        return store.find(ORDER).orElseThrow().status();
    }

    @Test
    void invoiceThenShipmentMoveTheOrderForward() {
        assertEquals("ordering", subscriber.name());
        subscriber.on(envelope("EVT-000002", invoiced()));
        assertEquals("INVOICED", status());
        subscriber.on(envelope("EVT-000003", shipped()));
        assertEquals("SHIPPED", status());
        assertEquals(0, store.duplicateEventsIgnored());
    }

    @Test
    void otherEventTypesAreNotThisModulesBusinessAndAreNotCounted() {
        subscriber.on(envelope("EVT-000001", new OrderConfirmed(ORDER, "C-100", LINES, 50_000L)));
        subscriber.on(envelope("EVT-000004", new OrderCancelled(ORDER, LINES)));
        assertEquals("CONFIRMED", status());
        assertEquals(0, store.duplicateEventsIgnored());
    }

    @Test
    void sameEventIdTwiceIsIgnoredAndCounted() {
        subscriber.on(envelope("EVT-000002", invoiced()));
        subscriber.on(envelope("EVT-000002", invoiced()));
        assertEquals("INVOICED", status());
        assertEquals(1, store.duplicateEventsIgnored());
    }

    @Test
    void differentEventIdForTheSameTransitionIsIgnoredByStateAndCounted() {
        subscriber.on(envelope("EVT-000002", invoiced()));
        subscriber.on(envelope("EVT-000009", invoiced()));
        assertEquals("INVOICED", status());
        assertEquals(1, store.duplicateEventsIgnored());
    }

    @Test
    void shipmentBeforeInvoiceIsAnInvalidTransitionAndIsIgnored() {
        subscriber.on(envelope("EVT-000003", shipped()));
        assertEquals("CONFIRMED", status());
        assertEquals(1, store.duplicateEventsIgnored());
        // the missing predecessor arrives, then the same shipment event is redelivered and now takes effect
        subscriber.on(envelope("EVT-000002", invoiced()));
        subscriber.on(envelope("EVT-000003", shipped()));
        assertEquals("SHIPPED", status());
    }

    @Test
    void lateEventsAfterCancellationNeverMoveTheOrder() {
        store.moveTo(ORDER, OrderStatus.CANCELLED);
        subscriber.on(envelope("EVT-000002", invoiced()));
        subscriber.on(envelope("EVT-000003", shipped()));
        assertEquals("CANCELLED", status());
        assertEquals(2, store.duplicateEventsIgnored());
    }

    @Test
    void eventForAnUnknownOrderIsIgnoredAndCounted() {
        subscriber.on(envelope("EVT-000005", new InvoiceIssued("ORD-000404", "INV-000009", 1L)));
        assertEquals(1, store.duplicateEventsIgnored());
        assertEquals("CONFIRMED", status());
    }

    @Test
    void resetForgetsProcessedEventIdsSoALabResetStartsClean() {
        subscriber.on(envelope("EVT-000002", invoiced()));
        store.reset();
        store.add(Order.confirmed(ORDER, "C-100", List.of(Order.line("P1", 2, 25_000L)), "2026-01-01T00:00:00Z"));
        subscriber.reset();
        subscriber.on(envelope("EVT-000002", invoiced()));
        assertEquals("INVOICED", status(), "after the reset the same event id (a restarted sequence) is applied again");
        assertEquals(0, store.duplicateEventsIgnored());
    }
}
