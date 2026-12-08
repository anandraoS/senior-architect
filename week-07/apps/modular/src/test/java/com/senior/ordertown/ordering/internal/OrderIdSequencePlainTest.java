package com.senior.ordertown.ordering.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Plain unit test (no Spring) of the order id sequence.
 */
class OrderIdSequencePlainTest {

    @Test
    void firstIdsCountUpFromOne() {
        OrderIdSequence sequence = new OrderIdSequence();
        assertEquals("ORD-000001", sequence.next());
        assertEquals("ORD-000002", sequence.next());
        assertEquals("ORD-000003", sequence.next());
    }

    @Test
    void resetRestartsAtOne() {
        OrderIdSequence sequence = new OrderIdSequence();
        sequence.next();
        sequence.next();
        sequence.reset();
        assertEquals("ORD-000001", sequence.next());
    }

    @Test
    @Timeout(30)
    void concurrentCallersNeverGetTheSameId() throws Exception {
        OrderIdSequence sequence = new OrderIdSequence();
        int threads = 8;
        int perThread = 50;
        Set<String> seen = ConcurrentHashMap.newKeySet();
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            Thread worker = new Thread(() -> {
                ready.countDown();
                try {
                    go.await();
                    for (int i = 0; i < perThread; i++) {
                        seen.add(sequence.next());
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
        assertEquals(threads * perThread, seen.size());
    }
}
