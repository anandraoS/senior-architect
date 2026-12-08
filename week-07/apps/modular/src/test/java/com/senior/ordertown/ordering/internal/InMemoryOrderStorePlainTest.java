package com.senior.ordertown.ordering.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit test (no Spring) of the thread-safe order store.
 */
class InMemoryOrderStorePlainTest {

    private static Order order(String id) {
        return Order.confirmed(id, "C-100", List.of(Order.line("P1", 2, 25_000L)), "2026-01-01T00:00:00Z");
    }

    @Test
    void findAndListReturnSnapshotsOrderedById() {
        InMemoryOrderStore store = new InMemoryOrderStore();
        store.add(order("ORD-000002"));
        store.add(order("ORD-000001"));
        assertEquals("ORD-000001", store.find("ORD-000001").orElseThrow().orderId());
        List<OrderView> all = store.list();
        assertEquals(2, all.size());
        assertEquals("ORD-000001", all.get(0).orderId());
        assertEquals("ORD-000002", all.get(1).orderId());
    }

    @Test
    void addingTheSameIdTwiceFails() {
        InMemoryOrderStore store = new InMemoryOrderStore();
        store.add(order("ORD-000001"));
        assertThrows(IllegalStateException.class, () -> store.add(order("ORD-000001")));
    }

    @Test
    void moveToAppliesAllowedTransitionAndReturnsLinesAndSnapshot() {
        InMemoryOrderStore store = new InMemoryOrderStore();
        store.add(order("ORD-000001"));
        InMemoryOrderStore.Move move = store.moveTo("ORD-000001", OrderStatus.INVOICED);
        assertEquals(InMemoryOrderStore.Outcome.APPLIED, move.outcome());
        assertEquals("INVOICED", move.view().status());
        assertEquals(List.of(new StockLine("P1", 2)), move.stockLines());
        assertEquals("INVOICED", store.find("ORD-000001").orElseThrow().status());
    }

    @Test
    void moveToRejectsInvalidTransitionAndKeepsTheState() {
        InMemoryOrderStore store = new InMemoryOrderStore();
        store.add(order("ORD-000001"));
        InMemoryOrderStore.Move move = store.moveTo("ORD-000001", OrderStatus.SHIPPED);
        assertEquals(InMemoryOrderStore.Outcome.REJECTED, move.outcome());
        assertEquals("CONFIRMED", move.view().status(), "the current state is reported");
        assertEquals("CONFIRMED", store.find("ORD-000001").orElseThrow().status());
    }

    @Test
    void moveToUnknownOrderIsReported() {
        InMemoryOrderStore store = new InMemoryOrderStore();
        InMemoryOrderStore.Move move = store.moveTo("ORD-000404", OrderStatus.CANCELLED);
        assertEquals(InMemoryOrderStore.Outcome.UNKNOWN_ORDER, move.outcome());
        assertNull(move.view());
        assertTrue(move.stockLines().isEmpty());
    }

    @Test
    void counterCountsAndResetClearsOrdersAndCounter() {
        InMemoryOrderStore store = new InMemoryOrderStore();
        store.add(order("ORD-000001"));
        store.recordDuplicateIgnored();
        store.recordDuplicateIgnored();
        assertEquals(2, store.duplicateEventsIgnored());
        store.reset();
        assertEquals(0, store.duplicateEventsIgnored());
        assertTrue(store.list().isEmpty());
    }

    @Test
    @Timeout(30)
    void concurrentCancelsHaveExactlyOneWinner() throws Exception {
        InMemoryOrderStore store = new InMemoryOrderStore();
        store.add(order("ORD-000001"));
        int threads = 8;
        AtomicInteger applied = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            Thread worker = new Thread(() -> {
                ready.countDown();
                try {
                    go.await();
                    InMemoryOrderStore.Move move = store.moveTo("ORD-000001", OrderStatus.CANCELLED);
                    if (move.outcome() == InMemoryOrderStore.Outcome.APPLIED) {
                        applied.incrementAndGet();
                    } else if (move.outcome() == InMemoryOrderStore.Outcome.REJECTED) {
                        rejected.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
            worker.start();
        }
        assertTrue(ready.await(10, TimeUnit.SECONDS));
        go.countDown();
        assertTrue(done.await(20, TimeUnit.SECONDS));
        assertEquals(1, applied.get());
        assertEquals(threads - 1, rejected.get());
        assertEquals("CANCELLED", store.find("ORD-000001").orElseThrow().status());
    }
}
