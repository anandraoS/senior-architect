package com.senior.ordertown.fulfilment.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.FulfilmentUnavailableException;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;
import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.fulfilment.internal.local.LocalFulfilmentPort;
import com.senior.ordertown.fulfilment.internal.local.LocalShipmentLedger;
import com.senior.ordertown.shared.DomainEvent;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit tests (no Spring, no bus) of the fulfilment subscriber with a hand-written fake {@link FulfilmentPort}
 * and a recording publisher: success, failure propagation (the bus would record FAILED), duplicates, cancellation, and
 * the ordering rule that the confirmation must be seen before the invoice event.
 */
class FulfilmentSubscriberPlainTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final List<StockLine> LINES = List.of(new StockLine("P1", 2));

    /** Hand-written fake of the port: records requests, can be told to fail. */
    private static final class FakePort implements FulfilmentPort {
        private final List<ShipmentRequest> requests = new ArrayList<>();
        private RuntimeException failure;
        private int sequence;

        @Override
        public ShipmentReceipt ship(ShipmentRequest request) {
            requests.add(request);
            if (failure != null) {
                throw failure;
            }
            sequence++;
            String digits = String.format("%06d", sequence);
            return new ShipmentReceipt("SHP-" + digits, request.orderId(), "SIMPOST", "TRK-" + digits, "SHIPPED");
        }
    }

    /** Hand-written fake of the shared-kernel publisher port. */
    private static final class RecordingPublisher implements EventPublisher {
        private final List<DomainEvent> published = new ArrayList<>();

        @Override
        public void publish(DomainEvent event) {
            published.add(event);
        }
    }

    private final InMemoryShipmentStore store = new InMemoryShipmentStore();
    private final ShipmentService service = new ShipmentService(store, Clock.fixed(NOW, ZoneOffset.UTC));
    private final FakePort port = new FakePort();
    private final RecordingPublisher publisher = new RecordingPublisher();
    private final FulfilmentSubscriber subscriber = new FulfilmentSubscriber(store, service, port, publisher);

    private static EventEnvelope envelope(String eventId, DomainEvent payload) {
        return new EventEnvelope(eventId, NOW, payload);
    }

    private static EventEnvelope confirmed(String eventId, String orderId) {
        return envelope(eventId, new OrderConfirmed(orderId, "C-100", LINES, 50000));
    }

    private static EventEnvelope invoiced(String eventId, String orderId) {
        return envelope(eventId, new InvoiceIssued(orderId, "INV-000001", 59000));
    }

    private static EventEnvelope cancelled(String eventId, String orderId) {
        return envelope(eventId, new OrderCancelled(orderId, LINES));
    }

    @Test
    void nameIsFulfilment() {
        assertEquals("fulfilment", subscriber.name());
    }

    @Test
    void orderConfirmedOnlyRemembersTheLines() {
        subscriber.on(confirmed("EVT-000001", "ORD-000001"));

        assertTrue(port.requests.isEmpty());
        assertTrue(publisher.published.isEmpty());
        assertEquals(LINES, store.linesOf("ORD-000001").orElseThrow());
    }

    @Test
    void invoiceIssuedShipsRecordsAndPublishesOrderShippedWithTheRememberedLines() {
        subscriber.on(confirmed("EVT-000001", "ORD-000001"));
        subscriber.on(invoiced("EVT-000002", "ORD-000001"));

        assertEquals(1, port.requests.size());
        assertEquals("ORD-000001", port.requests.get(0).orderId());
        assertEquals(LINES, port.requests.get(0).lines());

        ShipmentView view = service.findByOrder("ORD-000001").orElseThrow();
        assertEquals("SHP-000001", view.shipmentId());
        assertEquals("2026-01-15T10:00:00Z", view.shippedAt());

        assertEquals(1, publisher.published.size());
        OrderShipped shipped = assertInstanceOf(OrderShipped.class, publisher.published.get(0));
        assertEquals("ORD-000001", shipped.orderId());
        assertEquals("SHP-000001", shipped.shipmentId());
        assertEquals("TRK-000001", shipped.trackingCode());
        assertEquals(LINES, shipped.lines());
    }

    @Test
    void portFailurePropagatesAndLeavesNoShipmentAndNoEvent() {
        FulfilmentUnavailableException down = new FulfilmentUnavailableException("down");
        port.failure = down;
        subscriber.on(confirmed("EVT-000001", "ORD-000001"));

        FulfilmentUnavailableException thrown = assertThrows(FulfilmentUnavailableException.class,
                () -> subscriber.on(invoiced("EVT-000002", "ORD-000001")));

        assertSame(down, thrown);
        assertTrue(service.findByOrder("ORD-000001").isEmpty());
        assertTrue(publisher.published.isEmpty());
        assertEquals(0, service.duplicateEventsIgnored());
    }

    @Test
    void failedDeliveryIsNotMarkedProcessedSoARedeliveryShips() {
        port.failure = new FulfilmentUnavailableException("down");
        subscriber.on(confirmed("EVT-000001", "ORD-000001"));
        EventEnvelope invoice = invoiced("EVT-000002", "ORD-000001");
        assertThrows(FulfilmentUnavailableException.class, () -> subscriber.on(invoice));

        port.failure = null;
        subscriber.on(invoice);

        assertEquals(2, port.requests.size());
        assertEquals(1, publisher.published.size());
        assertTrue(service.findByOrder("ORD-000001").isPresent());
        assertEquals(0, service.duplicateEventsIgnored());
    }

    @Test
    void sameInvoiceEnvelopeDeliveredTwiceShipsOnce() {
        subscriber.on(confirmed("EVT-000001", "ORD-000001"));
        EventEnvelope invoice = invoiced("EVT-000002", "ORD-000001");
        subscriber.on(invoice);
        subscriber.on(invoice);

        assertEquals(1, port.requests.size());
        assertEquals(1, publisher.published.size());
        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void newInvoiceEventForAnAlreadyShippedOrderIsIgnoredAndCounted() {
        subscriber.on(confirmed("EVT-000001", "ORD-000001"));
        subscriber.on(invoiced("EVT-000002", "ORD-000001"));
        subscriber.on(invoiced("EVT-000009", "ORD-000001"));

        assertEquals(1, port.requests.size());
        assertEquals(1, publisher.published.size());
        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void cancelledOrderIsNeverShipped() {
        subscriber.on(confirmed("EVT-000001", "ORD-000001"));
        subscriber.on(cancelled("EVT-000002", "ORD-000001"));
        subscriber.on(invoiced("EVT-000003", "ORD-000001"));

        assertTrue(port.requests.isEmpty());
        assertTrue(publisher.published.isEmpty());
        assertTrue(service.list().isEmpty());
        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void redeliveringACancelledOrdersWholeLogChangesNothing() {
        EventEnvelope c1 = confirmed("EVT-000001", "ORD-000001");
        EventEnvelope c2 = cancelled("EVT-000002", "ORD-000001");
        EventEnvelope i3 = invoiced("EVT-000003", "ORD-000001");
        subscriber.on(c1);
        subscriber.on(c2);
        subscriber.on(i3);
        subscriber.on(c1);
        subscriber.on(c2);
        subscriber.on(i3);

        assertTrue(port.requests.isEmpty());
        assertTrue(publisher.published.isEmpty());
        assertEquals(4, service.duplicateEventsIgnored());
    }

    @Test
    void cancellationAfterShippingKeepsTheShipment() {
        subscriber.on(confirmed("EVT-000001", "ORD-000001"));
        subscriber.on(invoiced("EVT-000002", "ORD-000001"));
        subscriber.on(cancelled("EVT-000004", "ORD-000001"));

        assertEquals(1, service.list().size());
        assertEquals(1, publisher.published.size());
    }

    @Test
    void repeatedConfirmationIsCountedAndKeepsTheLines() {
        EventEnvelope first = confirmed("EVT-000001", "ORD-000001");
        subscriber.on(first);
        subscriber.on(first);

        assertEquals(1, service.duplicateEventsIgnored());
        assertEquals(LINES, store.linesOf("ORD-000001").orElseThrow());
    }

    @Test
    void repeatedCancellationIsCounted() {
        EventEnvelope first = cancelled("EVT-000002", "ORD-000001");
        subscriber.on(first);
        subscriber.on(first);

        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void invoiceBeforeConfirmationFailsUntilTheConfirmationArrives() {
        EventEnvelope invoice = invoiced("EVT-000002", "ORD-000001");
        assertThrows(IllegalStateException.class, () -> subscriber.on(invoice));
        assertTrue(port.requests.isEmpty());

        subscriber.on(confirmed("EVT-000001", "ORD-000001"));
        subscriber.on(invoice);

        assertEquals(1, port.requests.size());
        assertEquals(1, publisher.published.size());
    }

    @Test
    void orderShippedEventIsNotFulfilmentsBusiness() {
        subscriber.on(envelope("EVT-000001",
                new OrderShipped("ORD-000001", "SHP-000001", "TRK-000001", LINES)));

        assertTrue(port.requests.isEmpty());
        assertTrue(publisher.published.isEmpty());
        assertEquals(0, service.duplicateEventsIgnored());
    }

    @Test
    void twoOrdersThroughTheRealLocalPortGetSequentialShipments() {
        LocalShipmentLedger ledger = new LocalShipmentLedger();
        FulfilmentSubscriber local =
                new FulfilmentSubscriber(store, service, new LocalFulfilmentPort(ledger), publisher);

        local.on(confirmed("EVT-000001", "ORD-000001"));
        local.on(invoiced("EVT-000002", "ORD-000001"));
        local.on(confirmed("EVT-000003", "ORD-000002"));
        local.on(invoiced("EVT-000004", "ORD-000002"));

        assertEquals("SHP-000001", service.findByOrder("ORD-000001").orElseThrow().shipmentId());
        assertEquals("SHP-000002", service.findByOrder("ORD-000002").orElseThrow().shipmentId());
        assertEquals("TRK-000002", service.findByOrder("ORD-000002").orElseThrow().trackingCode());
        assertEquals(2, publisher.published.size());
    }
}
