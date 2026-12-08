package com.senior.fulfilment.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.fulfilment.domain.Shipment;
import com.senior.fulfilment.domain.ShipmentRules.Decision;
import com.senior.fulfilment.store.InMemoryShipmentStore.Outcome;

/**
 * Plain test (no Spring) of the in-memory store: ids, replay, conflict, reset, and the concurrency guarantee that the
 * decision and the creation are atomic. Latches release all threads at once; there are no sleeps.
 */
class InMemoryShipmentStorePlainTest {

    private static final List<Shipment.Line> P1X2 = List.of(new Shipment.Line("P1", 2));
    private static final List<Shipment.Line> P1X3 = List.of(new Shipment.Line("P1", 3));

    private static String order(int n) {
        return String.format("ORD-%06d", n);
    }

    @Test
    void firstShipmentIsSHP000001WithTrackingTRK000001() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        Outcome outcome = store.createOrReplay(order(1), P1X2);
        assertEquals(Decision.CREATE, outcome.decision());
        assertEquals("SHP-000001", outcome.shipment().shipmentId());
        assertEquals("TRK-000001", outcome.shipment().trackingCode());
        assertEquals("SIMPOST", outcome.shipment().carrier());
        assertEquals("SHIPPED", outcome.shipment().status());
        assertEquals(1, store.count());
    }

    @Test
    void sequenceCountsUpPerNewOrder() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        assertEquals("SHP-000001", store.createOrReplay(order(1), P1X2).shipment().shipmentId());
        assertEquals("SHP-000002", store.createOrReplay(order(2), P1X2).shipment().shipmentId());
        assertEquals("SHP-000003", store.createOrReplay(order(3), P1X3).shipment().shipmentId());
    }

    @Test
    void sameOrderWithSameLinesIsAReplayOfTheSameShipmentAndCreatesNothing() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        Outcome first = store.createOrReplay(order(1), P1X2);
        Outcome again = store.createOrReplay(order(1), P1X2);
        assertEquals(Decision.REPLAY, again.decision());
        assertEquals(first.shipment(), again.shipment());
        assertEquals(1, store.count());
    }

    @Test
    void sameOrderWithOtherLinesIsAConflictAndKeepsTheOriginal() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        Outcome first = store.createOrReplay(order(1), P1X2);
        Outcome conflict = store.createOrReplay(order(1), P1X3);
        assertEquals(Decision.CONFLICT, conflict.decision());
        assertEquals(first.shipment(), conflict.shipment());
        assertEquals(first.shipment(), store.find(order(1)).orElseThrow());
        assertEquals(1, store.count());
    }

    @Test
    void replayAndConflictDoNotBurnASequenceNumber() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        store.createOrReplay(order(1), P1X2);
        store.createOrReplay(order(1), P1X2);
        store.createOrReplay(order(1), P1X3);
        assertEquals("SHP-000002", store.createOrReplay(order(2), P1X2).shipment().shipmentId());
    }

    @Test
    void findReturnsStoredShipmentsAndEmptyForUnknownOrders() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        assertTrue(store.find(order(1)).isEmpty());
        store.createOrReplay(order(1), P1X2);
        assertEquals("SHP-000001", store.find(order(1)).orElseThrow().shipmentId());
        assertTrue(store.find(order(2)).isEmpty());
    }

    @Test
    void resetEmptiesTheStoreAndRestartsTheSequence() {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        store.createOrReplay(order(1), P1X2);
        store.createOrReplay(order(2), P1X2);
        store.reset();
        assertEquals(0, store.count());
        assertTrue(store.find(order(1)).isEmpty());
        assertEquals("SHP-000001", store.createOrReplay(order(9), P1X2).shipment().shipmentId());
    }

    @Test
    @Timeout(30)
    void concurrentRequestsForTheSameOrderAndLinesCreateExactlyOneShipment() throws Exception {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return store.createOrReplay(order(1), P1X2);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "all workers must be waiting at the start line");
            go.countDown();
            int creates = 0;
            int replays = 0;
            Set<String> ids = new HashSet<>();
            for (Future<Outcome> future : futures) {
                Outcome outcome = future.get(20, TimeUnit.SECONDS);
                ids.add(outcome.shipment().shipmentId());
                if (outcome.decision() == Decision.CREATE) {
                    creates++;
                } else if (outcome.decision() == Decision.REPLAY) {
                    replays++;
                }
            }
            assertEquals(1, creates, "exactly one request may create the shipment");
            assertEquals(threads - 1, replays);
            assertEquals(Set.of("SHP-000001"), ids);
            assertEquals(1, store.count());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @Timeout(30)
    void concurrentRequestsForTheSameOrderWithDifferentLinesYieldOneWinnerAndConflicts() throws Exception {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                List<Shipment.Line> lines = (i % 2 == 0) ? P1X2 : P1X3;
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return store.createOrReplay(order(1), lines);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "all workers must be waiting at the start line");
            go.countDown();
            int creates = 0;
            int replays = 0;
            int conflicts = 0;
            for (Future<Outcome> future : futures) {
                Outcome outcome = future.get(20, TimeUnit.SECONDS);
                if (outcome.decision() == Decision.CREATE) {
                    creates++;
                } else if (outcome.decision() == Decision.REPLAY) {
                    replays++;
                } else {
                    conflicts++;
                }
            }
            assertEquals(1, creates);
            assertEquals(threads / 2 - 1, replays, "the other requests with the winner's lines replay");
            assertEquals(threads / 2, conflicts, "every request with the other lines conflicts");
            assertEquals(1, store.count());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @Timeout(30)
    void concurrentRequestsForDifferentOrdersGetDistinctConsecutiveIds() throws Exception {
        InMemoryShipmentStore store = new InMemoryShipmentStore();
        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (int i = 1; i <= threads; i++) {
                String orderId = order(i);
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return store.createOrReplay(orderId, P1X2);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "all workers must be waiting at the start line");
            go.countDown();
            Set<String> ids = new HashSet<>();
            for (Future<Outcome> future : futures) {
                Outcome outcome = future.get(20, TimeUnit.SECONDS);
                assertEquals(Decision.CREATE, outcome.decision());
                ids.add(outcome.shipment().shipmentId());
            }
            Set<String> expected = new HashSet<>();
            for (int i = 1; i <= threads; i++) {
                expected.add(String.format("SHP-%06d", i));
            }
            assertEquals(expected, ids);
            assertEquals(threads, store.count());
        } finally {
            pool.shutdownNow();
        }
    }
}
