package com.senior.phonerush.admission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.support.Waits;

/**
 * Pure unit tests of one admission lane (no Spring, no database). Threads are coordinated with latches and bounded polls on
 * the gate's own counters, never with fixed sleeps.
 */
@Timeout(60)
class AdmissionGateTest {

    private static final Duration LIMIT = Duration.ofSeconds(10);

    private ExecutorService executor;

    @BeforeEach
    void startExecutor() {
        executor = Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "gate-test");
            thread.setDaemon(true);
            return thread;
        });
    }

    @AfterEach
    void stopExecutor() {
        executor.shutdownNow();
    }

    /** Occupies one permit of the gate until {@link #release()} is called. */
    private final class Holder {

        private final CountDownLatch entered = new CountDownLatch(1);
        private final CountDownLatch release = new CountDownLatch(1);
        private final Future<Integer> future;

        Holder(AdmissionGate gate) {
            future = executor.submit(() -> gate.execute(Long.MAX_VALUE, () -> {
                entered.countDown();
                Waits.await(release);
                return 1;
            }));
            Waits.await(entered);
        }

        void release() {
            release.countDown();
        }

        int finish() throws Exception {
            release();
            return future.get(10, TimeUnit.SECONDS);
        }
    }

    private static AdmissionGate bounded(int maxConcurrent, int maxQueue, long maxWaitMs) {
        return new AdmissionGate("test", AdmissionGate.Mode.BOUNDED, maxConcurrent, maxQueue, maxWaitMs);
    }

    @Test
    void maxConcurrencyIsNeverExceededUnderSixteenThreads() throws Exception {
        AdmissionGate gate = bounded(3, 100, 20_000);
        AtomicInteger current = new AtomicInteger();
        AtomicInteger max = new AtomicInteger();
        CountDownLatch release = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            futures.add(executor.submit(() -> gate.execute(Long.MAX_VALUE, () -> {
                int now = current.incrementAndGet();
                max.accumulateAndGet(now, Math::max);
                Waits.await(release);
                current.decrementAndGet();
                return 1;
            })));
        }
        Waits.until(LIMIT, () -> current.get() == 3 && gate.stats().waiting() == 13,
                () -> "current=" + current.get() + " " + gate.stats());
        assertEquals(3, gate.stats().inflight());
        release.countDown();
        for (Future<Integer> future : futures) {
            assertEquals(1, future.get(10, TimeUnit.SECONDS));
        }
        assertEquals(3, max.get());
        AdmissionGate.Stats stats = gate.stats();
        assertEquals(16L, stats.admitted());
        assertEquals(0L, stats.rejectedQueueFull());
        assertEquals(0L, stats.rejectedWaitTimeout());
        assertEquals(0, stats.inflight());
        assertEquals(0, stats.waiting());
    }

    @Test
    void aFullWaitingRoomGivesAdmissionRejected503WithRetryAfterOne() throws Exception {
        AdmissionGate gate = bounded(1, 1, 20_000);
        Holder holder = new Holder(gate);
        Future<Integer> waiter = executor.submit(() -> gate.execute(Long.MAX_VALUE, () -> 2));
        Waits.until(LIMIT, () -> gate.stats().waiting() == 1, () -> gate.stats().toString());

        ApiException e = assertThrows(ApiException.class, () -> gate.execute(Long.MAX_VALUE, () -> 3));
        assertEquals(503, e.status());
        assertEquals("admission_rejected", e.code());
        assertEquals(1, e.retryAfterSeconds());
        assertEquals(1L, gate.stats().rejectedQueueFull());
        assertEquals(0L, gate.stats().rejectedWaitTimeout());

        holder.finish();
        assertEquals(2, waiter.get(10, TimeUnit.SECONDS));
    }

    @Test
    void waitingLongerThanTheMaxWaitGivesAdmissionRejected() throws Exception {
        AdmissionGate gate = bounded(1, 5, 50);
        Holder holder = new Holder(gate);
        ApiException e = assertThrows(ApiException.class, () -> gate.execute(Long.MAX_VALUE, () -> 1));
        assertEquals(503, e.status());
        assertEquals("admission_rejected", e.code());
        assertEquals(1, e.retryAfterSeconds());
        assertEquals(1L, gate.stats().rejectedWaitTimeout());
        assertEquals(0L, gate.stats().rejectedQueueFull());
        holder.finish();
    }

    @Test
    void anAlreadySpentDeadlineGives504DeadlineExceededAndTheWorkNeverRuns() {
        AdmissionGate gate = bounded(2, 2, 100);
        AtomicBoolean ran = new AtomicBoolean();
        for (long remaining : new long[] {0L, -5L}) {
            ApiException e = assertThrows(ApiException.class, () -> gate.execute(remaining, () -> {
                ran.set(true);
                return 1;
            }));
            assertEquals(504, e.status());
            assertEquals("deadline_exceeded", e.code());
        }
        assertFalse(ran.get());
        assertEquals(0L, gate.stats().admitted());
    }

    @Test
    void aRemainingDeadlineSmallerThanTheMaxWaitCapsTheWait() throws Exception {
        AdmissionGate gate = bounded(1, 5, 30_000);
        Holder holder = new Holder(gate);
        long start = System.nanoTime();
        ApiException e = assertThrows(ApiException.class, () -> gate.execute(60, () -> 1));
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals("admission_rejected", e.code());
        assertTrue(elapsedMs < 10_000, "waited " + elapsedMs + " ms although the deadline left only 60 ms");
        assertEquals(1L, gate.stats().rejectedWaitTimeout());
        holder.finish();
    }

    @Test
    void thePermitIsReleasedWhenTheWorkThrows() {
        AdmissionGate gate = bounded(1, 0, 0);
        IllegalStateException boom = assertThrows(IllegalStateException.class, () -> gate.execute(Long.MAX_VALUE, () -> {
            throw new IllegalStateException("boom");
        }));
        assertEquals("boom", boom.getMessage());
        assertEquals(7, gate.<Integer>execute(Long.MAX_VALUE, () -> 7));
        AdmissionGate.Stats stats = gate.stats();
        assertEquals(0, stats.inflight());
        assertEquals(2L, stats.admitted());
        assertEquals(0L, stats.rejectedQueueFull());
    }

    @Test
    void unboundedModeAdmitsMoreThanMaxConcurrentAtTheSameTime() throws Exception {
        AdmissionGate gate = new AdmissionGate("test", AdmissionGate.Mode.UNBOUNDED, 2, 0, 0);
        CountDownLatch sixInside = new CountDownLatch(6);
        CountDownLatch release = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            futures.add(executor.submit(() -> gate.execute(Long.MAX_VALUE, () -> {
                sixInside.countDown();
                Waits.await(release);
                return 1;
            })));
        }
        Waits.await(sixInside);
        assertEquals(6, gate.stats().inflight());
        assertEquals("unbounded", gate.stats().mode());
        assertEquals(2, gate.stats().maxConcurrent());
        release.countDown();
        for (Future<Integer> future : futures) {
            assertEquals(1, future.get(10, TimeUnit.SECONDS));
        }
        assertEquals(6L, gate.stats().admitted());
        assertEquals(0L, gate.stats().rejectedQueueFull());
    }

    @Test
    void statsCountersAreConsistentAfterTimeoutsAndAdmissions() throws Exception {
        AdmissionGate gate = bounded(1, 2, 40);
        Holder holder = new Holder(gate);
        for (int i = 0; i < 2; i++) {
            ApiException e = assertThrows(ApiException.class, () -> gate.execute(Long.MAX_VALUE, () -> 1));
            assertEquals("admission_rejected", e.code());
        }
        holder.finish();
        assertEquals("done", gate.execute(Long.MAX_VALUE, () -> "done"));

        AdmissionGate.Stats stats = gate.stats();
        assertEquals("test", stats.lane());
        assertEquals("bounded", stats.mode());
        assertEquals(1, stats.maxConcurrent());
        assertEquals(2, stats.maxQueue());
        assertEquals(40L, stats.maxWaitMs());
        assertEquals(2L, stats.admitted());
        assertEquals(2L, stats.rejectedWaitTimeout());
        assertEquals(0L, stats.rejectedQueueFull());
        assertEquals(1, stats.peakWaiting());
        assertEquals(0, stats.waiting());
        assertEquals(0, stats.inflight());
    }

    @Test
    void anUncontendedCallReturnsTheWorkResultWithoutQueueing() {
        AdmissionGate gate = bounded(2, 2, 100);
        assertEquals("ok", gate.execute(Long.MAX_VALUE, () -> "ok"));
        assertEquals(0, gate.stats().peakWaiting());
        assertEquals(1L, gate.stats().admitted());
    }

    @Test
    void invalidConstructorArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> bounded(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> bounded(-1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> bounded(1, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> bounded(1, 1, -1));
        AdmissionGate smallest = bounded(1, 0, 0);
        assertEquals(1, smallest.stats().maxConcurrent());
    }
}
