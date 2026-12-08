package com.senior.payplay.provider.decorator;

import com.senior.payplay.port.ProviderResult.Outcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderMetricsTest {

    @Test
    void theSnapshotHasAllNineCountersInTheDocumentedOrderAndProvidersAscending() {
        ProviderMetrics metrics = new ProviderMetrics();
        metrics.record("walletly", ProviderMetrics.OP_CHARGE, Outcome.APPROVED, 10);
        metrics.record("cardco", ProviderMetrics.OP_CHARGE, Outcome.DECLINED, 10);

        Map<String, Map<String, Long>> snapshot = metrics.snapshot();

        assertEquals(List.of("cardco", "walletly"), List.copyOf(snapshot.keySet()));
        assertEquals(List.of("calls", "approved", "declined", "pending", "notProcessed", "unknown",
                "charges", "refunds", "queries"), List.copyOf(snapshot.get("cardco").keySet()));
    }

    @Test
    void anUnknownOperationCountsOnlyTheCallAndItsOutcome() {
        ProviderMetrics metrics = new ProviderMetrics();
        metrics.record("cardco", "other", Outcome.APPROVED, 1);

        Map<String, Long> c = metrics.snapshot().get("cardco");
        assertEquals(1L, c.get("calls"));
        assertEquals(1L, c.get("approved"));
        assertEquals(0L, c.get("charges"));
        assertEquals(0L, c.get("refunds"));
        assertEquals(0L, c.get("queries"));
    }

    @Test
    void resetClearsEveryCounter() {
        ProviderMetrics metrics = new ProviderMetrics();
        metrics.record("cardco", ProviderMetrics.OP_QUERY, Outcome.UNKNOWN, 1);
        metrics.reset();
        assertTrue(metrics.snapshot().isEmpty());
    }

    @Test
    @Timeout(30)
    void concurrentRecordsAreAllCounted() throws Exception {
        ProviderMetrics metrics = new ProviderMetrics();
        int threads = 8;
        int perThread = 5000;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        metrics.record("cardco", ProviderMetrics.OP_CHARGE, Outcome.APPROVED, 1);
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<Void> f : futures) {
                f.get(25, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        Map<String, Long> c = metrics.snapshot().get("cardco");
        assertEquals((long) threads * perThread, c.get("calls"));
        assertEquals((long) threads * perThread, c.get("approved"));
        assertEquals((long) threads * perThread, c.get("charges"));
    }

    @Test
    @Timeout(30)
    void aReaderNeverSeesMoreCallsThanOutcomes() throws Exception {
        ProviderMetrics metrics = new ProviderMetrics();
        AtomicBoolean stop = new AtomicBoolean();
        AtomicInteger violations = new AtomicInteger();
        CountDownLatch writing = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            List<Future<Void>> writers = new ArrayList<>();
            for (int t = 0; t < 2; t++) {
                writers.add(pool.submit(() -> {
                    writing.countDown();
                    while (!stop.get()) {
                        metrics.record("cardco", ProviderMetrics.OP_CHARGE, Outcome.APPROVED, 1);
                    }
                    return null;
                }));
            }
            Future<Void> reader = pool.submit(() -> {
                writing.await();
                for (int i = 0; i < 20_000; i++) {
                    Map<String, Long> c = metrics.snapshot().get("cardco");
                    // calls is incremented last and read first, so approved and charges can only be ahead of it
                    if (c != null && (c.get("calls") > c.get("approved") || c.get("calls") > c.get("charges"))) {
                        violations.incrementAndGet();
                    }
                }
                return null;
            });
            reader.get(25, TimeUnit.SECONDS);
            stop.set(true);
            for (Future<Void> w : writers) {
                w.get(5, TimeUnit.SECONDS);
            }
        } finally {
            stop.set(true);
            pool.shutdownNow();
        }
        assertEquals(0, violations.get());
    }
}
