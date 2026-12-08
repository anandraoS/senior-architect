package com.senior.ordertown.billing.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.shared.DomainEvent;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit tests (no Spring, no bus) of the billing subscriber with a hand-written recording publisher: the subscriber
 * is driven with envelopes exactly as the bus would deliver them, and what it publishes is observed.
 */
class BillingSubscriberPlainTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final List<StockLine> LINES = List.of(new StockLine("P1", 2));

    /** Hand-written fake of the shared-kernel publisher port. */
    private static final class RecordingPublisher implements EventPublisher {
        private final List<DomainEvent> published = new ArrayList<>();

        @Override
        public void publish(DomainEvent event) {
            published.add(event);
        }
    }

    private final RecordingPublisher publisher = new RecordingPublisher();
    private final InMemoryInvoiceStore store = new InMemoryInvoiceStore();
    private final InvoiceService service = new InvoiceService(store, Clock.fixed(NOW, ZoneOffset.UTC));
    private final BillingSubscriber subscriber = new BillingSubscriber(service, publisher);

    private static EventEnvelope envelope(String eventId, DomainEvent payload) {
        return new EventEnvelope(eventId, NOW, payload);
    }

    private static OrderConfirmed confirmed(String orderId, long subtotal) {
        return new OrderConfirmed(orderId, "C-100", LINES, subtotal);
    }

    @Test
    void nameIsBilling() {
        assertEquals("billing", subscriber.name());
    }

    @Test
    void orderConfirmedIssuesOneInvoiceAndPublishesInvoiceIssued() {
        subscriber.on(envelope("EVT-000001", confirmed("ORD-000001", 50000)));

        assertEquals(1, publisher.published.size());
        InvoiceIssued issued = assertInstanceOf(InvoiceIssued.class, publisher.published.get(0));
        assertEquals("ORD-000001", issued.orderId());
        assertEquals("INV-000001", issued.invoiceId());
        assertEquals(59000, issued.totalMinor());
    }

    @Test
    void publishedEventMatchesTheStoredInvoice() {
        subscriber.on(envelope("EVT-000001", confirmed("ORD-000001", 120000)));

        InvoiceView stored = service.findByOrder("ORD-000001").orElseThrow();
        InvoiceIssued issued = assertInstanceOf(InvoiceIssued.class, publisher.published.get(0));
        assertEquals(stored.invoiceId(), issued.invoiceId());
        assertEquals(stored.totalMinor(), issued.totalMinor());
        assertEquals(141600, issued.totalMinor());
    }

    @Test
    void sameEnvelopeDeliveredTwiceIssuesAndPublishesOnce() {
        EventEnvelope envelope = envelope("EVT-000001", confirmed("ORD-000001", 50000));
        subscriber.on(envelope);
        subscriber.on(envelope);

        assertEquals(1, publisher.published.size());
        assertEquals(1, service.list().size());
        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void newEventIdForAnOrderThatHasAnInvoiceIssuesAndPublishesNothing() {
        subscriber.on(envelope("EVT-000001", confirmed("ORD-000001", 50000)));
        subscriber.on(envelope("EVT-000007", confirmed("ORD-000001", 50000)));

        assertEquals(1, publisher.published.size());
        assertEquals(1, service.list().size());
        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void confirmationAfterCancellationPublishesNothing() {
        subscriber.on(envelope("EVT-000002", new OrderCancelled("ORD-000001", LINES)));
        subscriber.on(envelope("EVT-000001", confirmed("ORD-000001", 50000)));

        assertTrue(publisher.published.isEmpty());
        assertTrue(service.list().isEmpty());
        assertEquals(1, service.duplicateEventsIgnored());
    }

    @Test
    void cancellationAfterInvoicingKeepsTheInvoiceAndPublishesNothingMore() {
        subscriber.on(envelope("EVT-000001", confirmed("ORD-000001", 50000)));
        subscriber.on(envelope("EVT-000002", new OrderCancelled("ORD-000001", LINES)));

        assertEquals(1, publisher.published.size());
        assertEquals(1, service.list().size());
    }

    @Test
    void wholeLogRedeliveredToACancelledOrderChangesNothing() {
        EventEnvelope confirmedEnvelope = envelope("EVT-000001", confirmed("ORD-000001", 50000));
        EventEnvelope cancelledEnvelope = envelope("EVT-000002", new OrderCancelled("ORD-000001", LINES));
        subscriber.on(cancelledEnvelope);
        subscriber.on(confirmedEnvelope);
        subscriber.on(cancelledEnvelope);
        subscriber.on(confirmedEnvelope);

        assertTrue(publisher.published.isEmpty());
        assertTrue(service.list().isEmpty());
        assertEquals(3, service.duplicateEventsIgnored());
    }

    @Test
    void eventTypesBillingDoesNotHandleAreIgnoredSilently() {
        subscriber.on(envelope("EVT-000001", new InvoiceIssued("ORD-000001", "INV-000001", 59000)));
        subscriber.on(envelope("EVT-000002", new OrderShipped("ORD-000001", "SHP-000001", "TRK-000001", LINES)));

        assertTrue(publisher.published.isEmpty());
        assertTrue(service.list().isEmpty());
        assertEquals(0, service.duplicateEventsIgnored());
    }

    @Test
    void twoOrdersGetTwoInvoicesInOrder() {
        subscriber.on(envelope("EVT-000001", confirmed("ORD-000001", 50000)));
        subscriber.on(envelope("EVT-000004", confirmed("ORD-000002", 120000)));

        assertEquals(2, publisher.published.size());
        assertEquals("INV-000001", assertInstanceOf(InvoiceIssued.class, publisher.published.get(0)).invoiceId());
        assertEquals("INV-000002", assertInstanceOf(InvoiceIssued.class, publisher.published.get(1)).invoiceId());
    }

    @Test
    void zeroSubtotalStillGetsAnInvoiceWithZeroTax() {
        subscriber.on(envelope("EVT-000001", confirmed("ORD-000001", 0)));

        InvoiceView invoice = service.findByOrder("ORD-000001").orElseThrow();
        assertEquals(0, invoice.taxMinor());
        assertEquals(0, invoice.totalMinor());
        assertEquals(1, publisher.published.size());
    }
}
