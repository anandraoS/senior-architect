package com.senior.payplay.observer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentEventBusTest {

    static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    static PaymentDomainEvent event(String type, String paymentId) {
        return new PaymentDomainEvent(type, paymentId, "O1", "detail", NOW);
    }

    @Test
    void deliversToEveryListenerInSubscriptionOrder() {
        PaymentEventBus bus = new PaymentEventBus();
        List<String> calls = new ArrayList<>();
        bus.subscribe(e -> calls.add("first:" + e.type()));
        bus.subscribe(e -> calls.add("second:" + e.type()));
        bus.subscribe(e -> calls.add("third:" + e.type()));
        bus.publish(event("payment.created", "PAY-000001"));
        bus.publish(event("refund.completed", "PAY-000001"));
        assertEquals(List.of("first:payment.created", "second:payment.created", "third:payment.created",
                "first:refund.completed", "second:refund.completed", "third:refund.completed"), calls);
        assertEquals(3, bus.listenerCount());
    }

    @Test
    void aFailingListenerIsCountedAndNeverStopsTheOthersOrThePublisher() {
        PaymentEventBus bus = new PaymentEventBus();
        List<String> seen = new ArrayList<>();
        bus.subscribe(e -> seen.add("before"));
        bus.subscribe(e -> {
            throw new IllegalStateException("boom");
        });
        bus.subscribe(e -> seen.add("after"));
        assertDoesNotThrow(() -> bus.publish(event("payment.created", "PAY-000001")));
        assertEquals(List.of("before", "after"), seen);
        assertEquals(1, bus.listenerFailures());
        assertDoesNotThrow(() -> bus.publish(event("payment.created", "PAY-000002")));
        assertEquals(2, bus.listenerFailures());
    }

    @Test
    void countsByTypeAreSortedAndCountEveryPublishedEvent() {
        PaymentEventBus bus = new PaymentEventBus();
        bus.publish(event("payment.state_changed", "PAY-000001"));
        bus.publish(event("payment.created", "PAY-000001"));
        bus.publish(event("payment.state_changed", "PAY-000001"));
        Map<String, Long> counts = bus.countsByType();
        assertEquals(List.of("payment.created", "payment.state_changed"), new ArrayList<>(counts.keySet()));
        assertEquals(1L, counts.get("payment.created"));
        assertEquals(2L, counts.get("payment.state_changed"));
    }

    @Test
    void eventsAreCountedEvenWhenAListenerFailsOnThem() {
        PaymentEventBus bus = new PaymentEventBus();
        bus.subscribe(e -> {
            throw new IllegalStateException("boom");
        });
        bus.publish(event("payment.created", "PAY-000001"));
        assertEquals(1L, bus.countsByType().get("payment.created"));
        assertEquals(1, bus.listenerFailures());
    }

    @Test
    void countsByTypeReturnsACopy() {
        PaymentEventBus bus = new PaymentEventBus();
        bus.publish(event("payment.created", "PAY-000001"));
        Map<String, Long> copy = bus.countsByType();
        copy.put("tampered", 99L);
        assertEquals(List.of("payment.created"), new ArrayList<>(bus.countsByType().keySet()));
    }

    @Test
    void resetClearsCountersButKeepsSubscriptions() {
        PaymentEventBus bus = new PaymentEventBus();
        List<String> seen = new ArrayList<>();
        bus.subscribe(e -> seen.add(e.type()));
        bus.subscribe(e -> {
            throw new IllegalStateException("boom");
        });
        bus.publish(event("payment.created", "PAY-000001"));
        bus.reset();
        assertEquals(0, bus.listenerFailures());
        assertTrue(bus.countsByType().isEmpty());
        assertEquals(2, bus.listenerCount());
        bus.publish(event("payment.created", "PAY-000002"));
        assertEquals(2, seen.size());
        assertEquals(1, bus.listenerFailures());
    }

    @Test
    void nullListenerAndNullEventAreRejected() {
        PaymentEventBus bus = new PaymentEventBus();
        assertThrows(NullPointerException.class, () -> bus.subscribe(null));
        assertThrows(NullPointerException.class, () -> bus.publish(null));
        assertEquals(0, bus.listenerCount());
    }

    @Test
    @Timeout(30)
    void concurrentPublishersLoseNoCount() throws Exception {
        PaymentEventBus bus = new PaymentEventBus();
        CounterListener counter = new CounterListener();
        bus.subscribe(counter);
        int threads = 8;
        int perThread = 500;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch go = new CountDownLatch(1);
            CountDownLatch done = new CountDownLatch(threads);
            for (int t = 0; t < threads; t++) {
                pool.execute(() -> {
                    try {
                        go.await();
                        for (int i = 0; i < perThread; i++) {
                            bus.publish(event("payment.created", "PAY-000001"));
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
            }
            go.countDown();
            assertTrue(done.await(20, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        long expected = (long) threads * perThread;
        assertEquals(expected, bus.countsByType().get("payment.created"));
        assertEquals(expected, counter.counts().get("payment.created"));
        assertEquals(0, bus.listenerFailures());
    }
}
