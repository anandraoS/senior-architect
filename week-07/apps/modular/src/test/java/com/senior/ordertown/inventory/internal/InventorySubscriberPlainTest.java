package com.senior.ordertown.inventory.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.shared.DomainEvent;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit test (no Spring) of {@link InventorySubscriber}: commit on shipment, release on cancellation, idempotence
 * by event id AND by reservation state, counters, and replays.
 */
class InventorySubscriberPlainTest {

    private static final List<StockLine> LINES = List.of(new StockLine("P1", 2));

    private InMemoryInventory inventory;
    private InventorySubscriber subscriber;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventory();
        subscriber = new InventorySubscriber(inventory);
        inventory.reserve("ORD-000001", LINES);
    }

    private static EventEnvelope envelope(String eventId, DomainEvent payload) {
        return new EventEnvelope(eventId, Instant.parse("2026-01-01T00:00:00Z"), payload);
    }

    private static OrderShipped shipped(String orderId) {
        return new OrderShipped(orderId, "SHP-000001", "TRK-000001", LINES);
    }

    private StockView p1() {
        return inventory.stock("P1").orElseThrow();
    }

    @Test
    void orderShippedCommitsTheReservation() {
        assertEquals("inventory", subscriber.name());
        subscriber.on(envelope("EVT-000003", shipped("ORD-000001")));
        assertEquals(new StockView("P1", 3, 0, 3), p1());
        assertEquals(0, inventory.duplicateEventsIgnored());
    }

    @Test
    void orderCancelledReleasesTheReservation() {
        subscriber.on(envelope("EVT-000002", new OrderCancelled("ORD-000001", LINES)));
        assertEquals(new StockView("P1", 5, 0, 5), p1());
        assertEquals(0, inventory.duplicateEventsIgnored());
    }

    @Test
    void otherEventTypesAreIgnoredWithoutCounting() {
        subscriber.on(envelope("EVT-000001", new OrderConfirmed("ORD-000001", "C-100", LINES, 50_000L)));
        subscriber.on(envelope("EVT-000002", new InvoiceIssued("ORD-000001", "INV-000001", 59_000L)));
        assertEquals(new StockView("P1", 5, 2, 3), p1());
        assertEquals(0, inventory.duplicateEventsIgnored());
    }

    @Test
    void sameEventIdTwiceIsAppliedOnceAndCounted() {
        subscriber.on(envelope("EVT-000003", shipped("ORD-000001")));
        subscriber.on(envelope("EVT-000003", shipped("ORD-000001")));
        assertEquals(new StockView("P1", 3, 0, 3), p1());
        assertEquals(1, inventory.duplicateEventsIgnored());
    }

    @Test
    void differentEventIdForTheSameShipmentIsIgnoredByReservationStateAndCounted() {
        subscriber.on(envelope("EVT-000003", shipped("ORD-000001")));
        subscriber.on(envelope("EVT-000099", shipped("ORD-000001")));
        assertEquals(new StockView("P1", 3, 0, 3), p1());
        assertEquals(1, inventory.duplicateEventsIgnored());
    }

    @Test
    void cancelAfterShipAndShipAfterCancelAreIgnoredAndCounted() {
        subscriber.on(envelope("EVT-000003", shipped("ORD-000001")));
        subscriber.on(envelope("EVT-000004", new OrderCancelled("ORD-000001", LINES)));
        assertEquals(new StockView("P1", 3, 0, 3), p1(), "a shipped order cannot be released");

        inventory.reserve("ORD-000002", LINES);
        subscriber.on(envelope("EVT-000005", new OrderCancelled("ORD-000002", LINES)));
        subscriber.on(envelope("EVT-000006", shipped("ORD-000002")));
        assertEquals(new StockView("P1", 3, 0, 3), p1(), "a cancelled order cannot be committed");
        assertEquals(2, inventory.duplicateEventsIgnored());
    }

    @Test
    void replayOfTheWholeLogChangesNothingAndCountsEveryReplay() {
        List<EventEnvelope> log = List.of(
                envelope("EVT-000001", new OrderConfirmed("ORD-000001", "C-100", LINES, 50_000L)),
                envelope("EVT-000002", new InvoiceIssued("ORD-000001", "INV-000001", 59_000L)),
                envelope("EVT-000003", shipped("ORD-000001")));
        log.forEach(subscriber::on);
        StockView afterFirstPass = p1();
        log.forEach(subscriber::on);
        log.forEach(subscriber::on);
        assertEquals(afterFirstPass, p1());
        assertEquals(new StockView("P1", 3, 0, 3), p1());
        assertEquals(2, inventory.duplicateEventsIgnored(), "only the shipment is this module's type: replayed twice");
    }

    @Test
    void resetForgetsProcessedEventIds() {
        subscriber.on(envelope("EVT-000003", shipped("ORD-000001")));
        inventory.reset();
        subscriber.reset();
        inventory.reserve("ORD-000001", LINES);
        subscriber.on(envelope("EVT-000003", shipped("ORD-000001")));
        assertEquals(new StockView("P1", 3, 0, 3), p1(), "the restarted event sequence is applied again");
        assertEquals(0, inventory.duplicateEventsIgnored());
    }
}
