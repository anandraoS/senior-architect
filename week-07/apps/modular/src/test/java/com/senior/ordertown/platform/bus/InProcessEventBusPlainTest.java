package com.senior.ordertown.platform.bus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain test (no Spring context) of {@link InProcessEventBus}: ids, FIFO with nested publishes, isolation, the sticky
 * injected failure, redelivery and the lazy subscriber lookup. The bus is built through its Supplier constructor, which is
 * exactly what the Spring constructor delegates to. GENERATED / NOT EXECUTED.
 */
@Timeout(30)
class InProcessEventBusPlainTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-04T05:06:07.900Z"), ZoneOffset.UTC);

    /** A hand-written fake subscriber that records what it receives and runs an optional behaviour. */
    static final class Recorder implements EventSubscriber {
        private final String name;
        private final List<String> journal;
        final List<EventEnvelope> received = new ArrayList<>();
        Consumer<EventEnvelope> behaviour = e -> { };

        Recorder(String name, List<String> journal) {
            this.name = name;
            this.journal = journal;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public void on(EventEnvelope envelope) {
            received.add(envelope);
            journal.add(name + ":" + envelope.type() + ":" + envelope.eventId());
            behaviour.accept(envelope);
        }
    }

    private final List<String> journal = new ArrayList<>();
    private final EventLog log = new EventLog();
    private final FailureSwitch failures = new FailureSwitch();
    private final Recorder billing = new Recorder("billing", journal);
    private final Recorder fulfilment = new Recorder("fulfilment", journal);
    private final Recorder inventory = new Recorder("inventory", journal);
    private final Recorder ordering = new Recorder("ordering", journal);

    private InProcessEventBus newBus(EventSubscriber... subscribers) {
        return new InProcessEventBus(() -> List.of(subscribers), CLOCK, log, failures);
    }

    private static OrderConfirmed confirmed(String orderId) {
        return new OrderConfirmed(orderId, "C-100", List.of(new StockLine("P1", 2)), 50000L);
    }

    private static InvoiceIssued invoiced(String orderId) {
        return new InvoiceIssued(orderId, "INV-000001", 59000L);
    }

    private static List<String> orderIds(Recorder recorder) {
        List<String> ids = new ArrayList<>();
        for (EventEnvelope envelope : recorder.received) {
            ids.add(envelope.payload().orderId());
        }
        return ids;
    }

    @Test
    void publishAssignsSequentialIdsAndSecondsTimeAndDeliversToEverySubscriber() {
        InProcessEventBus bus = newBus(billing, fulfilment, ordering);
        bus.publish(confirmed("ORD-000001"));
        bus.publish(confirmed("ORD-000002"));
        List<EventLog.Entry> entries = log.snapshot();
        assertEquals(2, entries.size());
        assertEquals("EVT-000001", entries.get(0).envelope().eventId());
        assertEquals("EVT-000002", entries.get(1).envelope().eventId());
        assertEquals(Instant.parse("2026-03-04T05:06:07Z"), entries.get(0).envelope().occurredAt());
        for (EventLog.Entry entry : entries) {
            assertEquals(3, entry.deliveries().size());
            for (Delivery delivery : entry.deliveries()) {
                assertEquals(Delivery.Status.DELIVERED, delivery.status());
            }
        }
        assertEquals(List.of(
                "billing:OrderConfirmed:EVT-000001", "fulfilment:OrderConfirmed:EVT-000001",
                "ordering:OrderConfirmed:EVT-000001", "billing:OrderConfirmed:EVT-000002",
                "fulfilment:OrderConfirmed:EVT-000002", "ordering:OrderConfirmed:EVT-000002"), journal);
    }

    @Test
    void subscribersAreSortedByNameNotByLookupOrder() {
        InProcessEventBus bus = newBus(ordering, inventory, billing, fulfilment);
        bus.publish(confirmed("ORD-000001"));
        assertEquals(List.of(
                "billing:OrderConfirmed:EVT-000001", "fulfilment:OrderConfirmed:EVT-000001",
                "inventory:OrderConfirmed:EVT-000001", "ordering:OrderConfirmed:EVT-000001"), journal);
    }

    @Test
    void anEventPublishedByAHandlerIsDeliveredAfterTheCurrentEventFinished() {
        InProcessEventBus bus = newBus(billing, fulfilment, ordering);
        billing.behaviour = e -> {
            if (e.payload() instanceof OrderConfirmed) {
                bus.publish(invoiced(e.payload().orderId())); // re-entrant: enqueued, not delivered now, no deadlock
            }
        };
        bus.publish(confirmed("ORD-000001"));
        assertEquals(List.of(
                "billing:OrderConfirmed:EVT-000001", "fulfilment:OrderConfirmed:EVT-000001",
                "ordering:OrderConfirmed:EVT-000001", "billing:InvoiceIssued:EVT-000002",
                "fulfilment:InvoiceIssued:EVT-000002", "ordering:InvoiceIssued:EVT-000002"), journal);
    }

    @Test
    void deliveryIsFifoAlsoForEventsPublishedByEventsPublishedByHandlers() {
        InProcessEventBus bus = newBus(billing);
        billing.behaviour = e -> {
            String id = e.payload().orderId();
            if ("ORD-000001".equals(id)) {
                bus.publish(invoiced("ORD-000002"));
                bus.publish(invoiced("ORD-000003"));
            } else if ("ORD-000002".equals(id)) {
                bus.publish(invoiced("ORD-000004"));
            }
        };
        bus.publish(confirmed("ORD-000001"));
        assertEquals(List.of("ORD-000001", "ORD-000002", "ORD-000003", "ORD-000004"), orderIds(billing));
        assertEquals("EVT-000004", billing.received.get(3).eventId());
    }

    @Test
    void aFailingSubscriberIsIsolatedAndRecordedFailedWithTheClassNameOnly() {
        InProcessEventBus bus = newBus(billing, fulfilment, ordering);
        fulfilment.behaviour = e -> {
            throw new IllegalStateException("secret detail");
        };
        bus.publish(confirmed("ORD-000001")); // does not throw
        assertEquals(1, billing.received.size());
        assertEquals(1, ordering.received.size());
        List<Delivery> deliveries = log.snapshot().get(0).deliveries();
        assertEquals(Delivery.Status.DELIVERED, deliveries.get(0).status());
        assertEquals("fulfilment", deliveries.get(1).subscriber());
        assertEquals(Delivery.Status.FAILED, deliveries.get(1).status());
        assertEquals("IllegalStateException", deliveries.get(1).error());
        assertFalse(deliveries.get(1).error().contains("secret"));
        assertEquals(Delivery.Status.DELIVERED, deliveries.get(2).status());
    }

    @Test
    void theInjectedFailureIsThrownBeforeTheSubscriberCodeRuns() {
        InProcessEventBus bus = newBus(billing, fulfilment, ordering);
        failures.arm("billing");
        bus.publish(confirmed("ORD-000001"));
        assertTrue(billing.received.isEmpty(), "billing code must not run while its failure is armed");
        assertEquals(1, fulfilment.received.size());
        List<Delivery> deliveries = log.snapshot().get(0).deliveries();
        assertEquals("billing", deliveries.get(0).subscriber());
        assertEquals(Delivery.Status.FAILED, deliveries.get(0).status());
        assertEquals("InjectedFailureException", deliveries.get(0).error());
        assertEquals(Delivery.Status.DELIVERED, deliveries.get(1).status());
    }

    @Test
    void theInjectedFailureIsStickyAndTheResetClearsItTheLogAndTheSequence() {
        InProcessEventBus bus = newBus(billing, fulfilment);
        failures.arm("billing");
        bus.publish(confirmed("ORD-000001"));
        bus.publish(confirmed("ORD-000002"));
        assertTrue(billing.received.isEmpty());
        for (EventLog.Entry entry : log.snapshot()) {
            assertTrue(entry.deliveries().get(0).isFailed());
        }
        bus.reset();
        assertEquals("none", failures.current());
        assertEquals(0, log.size());
        bus.publish(confirmed("ORD-000003"));
        assertEquals("EVT-000001", log.snapshot().get(0).envelope().eventId());
        assertEquals(1, billing.received.size());
    }

    @Test
    void redeliverSendsTheEventToEverySubscriberAgainWithoutANewId() {
        InProcessEventBus bus = newBus(billing, fulfilment, ordering);
        bus.publish(confirmed("ORD-000001"));
        assertEquals(3, bus.redeliver("EVT-000001"));
        assertEquals(2, billing.received.size());
        assertEquals(2, fulfilment.received.size());
        assertEquals(2, ordering.received.size());
        assertEquals("EVT-000001", billing.received.get(1).eventId());
        assertEquals(1, log.size());
        bus.publish(confirmed("ORD-000002"));
        assertEquals("EVT-000002", log.snapshot().get(1).envelope().eventId());
    }

    @Test
    void redeliverOfAnUnknownEventIsEventNotFound() {
        InProcessEventBus bus = newBus(billing);
        DomainException e = assertThrows(DomainException.class, () -> bus.redeliver("EVT-000009"));
        assertEquals(ErrorKind.NOT_FOUND, e.kind());
        assertEquals("event_not_found", e.code());
        bus.publish(confirmed("ORD-000001"));
        bus.reset();
        assertThrows(DomainException.class, () -> bus.redeliver("EVT-000001"));
    }

    @Test
    void redeliverFailedRetriesOnlyTheFailedPairsInEventOrder() {
        InProcessEventBus bus = newBus(billing, fulfilment, ordering);
        failures.arm("billing");
        bus.publish(confirmed("ORD-000001"));
        bus.publish(confirmed("ORD-000002"));
        failures.arm("none");
        assertEquals(new InProcessEventBus.RedeliveryResult(2, 0), bus.redeliverFailed());
        assertEquals(List.of("EVT-000001", "EVT-000002"),
                billing.received.stream().map(EventEnvelope::eventId).toList());
        assertEquals(2, fulfilment.received.size(), "only the failed subscriber is retried");
        assertEquals(2, ordering.received.size());
        for (EventLog.Entry entry : log.snapshot()) {
            for (Delivery delivery : entry.deliveries()) {
                assertEquals(Delivery.Status.DELIVERED, delivery.status());
            }
        }
        assertEquals(new InProcessEventBus.RedeliveryResult(0, 0), bus.redeliverFailed());
    }

    @Test
    void redeliverFailedCountsDeliveriesThatFailAgain() {
        InProcessEventBus bus = newBus(billing, fulfilment);
        failures.arm("billing");
        bus.publish(confirmed("ORD-000001"));
        assertEquals(new InProcessEventBus.RedeliveryResult(1, 1), bus.redeliverFailed());
        assertEquals(new InProcessEventBus.RedeliveryResult(1, 1), bus.redeliverFailed());
        failures.arm("none");
        assertEquals(new InProcessEventBus.RedeliveryResult(1, 0), bus.redeliverFailed());
        assertEquals(new InProcessEventBus.RedeliveryResult(0, 0), bus.redeliverFailed());
    }

    @Test
    void eventsPublishedByARetriedHandlerAreDeliveredRightAfterTheRetry() {
        InProcessEventBus bus = newBus(billing, fulfilment, ordering);
        billing.behaviour = e -> {
            if (e.payload() instanceof OrderConfirmed) {
                bus.publish(invoiced(e.payload().orderId()));
            }
        };
        failures.arm("billing");
        bus.publish(confirmed("ORD-000001"));
        assertEquals(1, log.size());
        failures.arm("none");
        assertEquals(new InProcessEventBus.RedeliveryResult(1, 0), bus.redeliverFailed());
        assertEquals(2, log.size());
        EventLog.Entry second = log.snapshot().get(1);
        assertEquals("InvoiceIssued", second.envelope().type());
        assertEquals(3, second.deliveries().size());
        for (Delivery delivery : second.deliveries()) {
            assertEquals(Delivery.Status.DELIVERED, delivery.status());
        }
    }

    @Test
    void theSubscriberListIsLookedUpLazilyAndOnlyOnce() {
        AtomicInteger lookups = new AtomicInteger();
        InProcessEventBus bus = new InProcessEventBus(() -> {
            lookups.incrementAndGet();
            return List.of(billing);
        }, CLOCK, log, failures);
        assertEquals(0, lookups.get(), "the constructor must not resolve subscribers (constructor cycle)");
        bus.publish(confirmed("ORD-000001"));
        bus.publish(confirmed("ORD-000002"));
        bus.redeliver("EVT-000001");
        bus.redeliverFailed();
        assertEquals(1, lookups.get());
    }

    @Test
    void exclusiveSectionsAreReentrantReleaseTheLockOnFailureAndMayPublish() throws InterruptedException {
        InProcessEventBus bus = newBus(billing);
        Integer nested = bus.callExclusively(() -> bus.callExclusively(() -> 42));
        assertEquals(42, nested.intValue());
        Integer logged = bus.callExclusively(() -> {
            bus.publish(confirmed("ORD-000001"));
            return log.size();
        });
        assertEquals(1, logged.intValue());
        assertThrows(IllegalStateException.class, () -> bus.callExclusively(() -> {
            throw new IllegalStateException("boom");
        }));
        Thread other = new Thread(() -> bus.publish(confirmed("ORD-000002")));
        other.start();
        other.join(5000);
        assertFalse(other.isAlive(), "the bus lock must have been released");
        assertEquals(2, log.size());
    }
}
