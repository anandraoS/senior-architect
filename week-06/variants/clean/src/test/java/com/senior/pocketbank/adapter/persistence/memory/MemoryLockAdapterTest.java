package com.senior.pocketbank.adapter.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.usecase.AuditResponse;
import com.senior.pocketbank.usecase.RecordingTransferOutput;

/**
 * Adapter test of the global lock of the memory persistence (no Spring): units of work never interleave, opposite
 * transfers cannot deadlock, concurrent requests with one key produce one transfer. Barriers and latches start the threads
 * together; every wait is bounded and every test has a timeout.
 */
class MemoryLockAdapterTest {

    private final MemoryWorld world = new MemoryWorld();

    private ExecutorService pool(int threads) {
        return Executors.newFixedThreadPool(threads);
    }

    @Test
    @Timeout(30)
    void unitsOfWorkAreMutuallyExclusive() throws Exception {
        int threads = 8;
        int rounds = 200;
        int[] counter = {0};
        AtomicInteger inside = new AtomicInteger();
        AtomicInteger maxInside = new AtomicInteger();
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = pool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    go.await();
                    for (int r = 0; r < rounds; r++) {
                        world.transactions.execute(() -> {
                            int now = inside.incrementAndGet();
                            maxInside.accumulateAndGet(now, Math::max);
                            int read = counter[0];
                            Thread.yield(); // widen the race window: without the lock the lost updates show up here
                            counter[0] = read + 1;
                            inside.decrementAndGet();
                            return null;
                        });
                    }
                    return null;
                }));
            }
            go.countDown();
            for (Future<?> future : futures) {
                future.get(20, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, maxInside.get(), "never two units inside at the same time");
        assertEquals(threads * rounds, counter[0], "no lost update");
        assertFalse(world.store.isLockHeld());
    }

    @Test
    @Timeout(30)
    void oppositeTransfersCannotDeadlockAndKeepTheMoney() throws Exception {
        int perDirection = 10;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = pool(2 * perDirection);
        try {
            List<Future<RecordingTransferOutput>> futures = new ArrayList<>();
            for (int i = 0; i < perDirection; i++) {
                final String forwardKey = "fwd-key-" + i;
                final String backwardKey = "bwd-key-" + i;
                futures.add(pool.submit(() -> {
                    go.await();
                    return world.transfer(forwardKey, "ACC-A", "ACC-B", 1_000);
                }));
                futures.add(pool.submit(() -> {
                    go.await();
                    return world.transfer(backwardKey, "ACC-B", "ACC-A", 1_000);
                }));
            }
            go.countDown();
            for (Future<RecordingTransferOutput> future : futures) {
                assertEquals(List.of("success"), future.get(20, TimeUnit.SECONDS).calls());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100_000L, world.balance("ACC-A"));
        assertEquals(100_000L, world.balance("ACC-B"));
        AuditResponse audit = world.audit.execute();
        assertTrue(audit.balanced());
        assertEquals(2L * perDirection, audit.transfers());
    }

    @Test
    @Timeout(30)
    void concurrentRequestsWithOneKeyProduceOneTransferAndTheRestAreReplays() throws Exception {
        int threads = 8;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = pool(threads);
        int successes = 0;
        int replays = 0;
        try {
            List<Future<RecordingTransferOutput>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    go.await();
                    return world.transfer("same-key-0001", "ACC-A", "ACC-B", 10_000);
                }));
            }
            go.countDown();
            for (Future<RecordingTransferOutput> future : futures) {
                List<String> calls = future.get(20, TimeUnit.SECONDS).calls();
                if (calls.equals(List.of("success"))) {
                    successes++;
                } else if (calls.equals(List.of("replay"))) {
                    replays++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, successes);
        assertEquals(threads - 1, replays);
        assertEquals(90_000L, world.balance("ACC-A"));
        assertEquals(1L, world.transfers.countTransfers());
    }

    @Test
    @Timeout(30)
    void theLockIsFreeAgainAfterAFailedUnitSoAnotherThreadCanRun() throws Exception {
        try {
            world.transactions.execute(() -> {
                throw new IllegalStateException("boom");
            });
        } catch (IllegalStateException expected) {
            // the unit failed on purpose
        }
        ExecutorService pool = pool(1);
        try {
            Callable<String> task = () -> world.transactions.execute(() -> "ran");
            Future<String> other = pool.submit(task);
            assertEquals("ran", other.get(10, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertFalse(world.store.isLockHeld());
    }

    @Test
    @Timeout(30)
    void aReaderWaitsWhileAUnitIsRunningSoItNeverSeesAHalfAppliedTransfer() throws Exception {
        CountDownLatch insideUnit = new CountDownLatch(1);
        CountDownLatch releaseUnit = new CountDownLatch(1);
        ExecutorService pool = pool(2);
        try {
            Callable<Object> writeTask = () -> world.transactions.execute(() -> {
                world.accounts.save(world.accounts.findById("ACC-A").orElseThrow().debit(500));
                insideUnit.countDown();
                try {
                    if (!releaseUnit.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("the test did not release the unit");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
                world.accounts.save(world.accounts.findById("ACC-B").orElseThrow().credit(500));
                return null;
            });
            Future<Object> writer = pool.submit(writeTask);
            assertTrue(insideUnit.await(10, TimeUnit.SECONDS));
            Callable<AuditResponse> readTask = world.audit::execute;
            Future<AuditResponse> reader = pool.submit(readTask);
            // the reader needs the global lock, so it cannot finish while the writer is between debit and credit
            try {
                reader.get(300, TimeUnit.MILLISECONDS);
                throw new AssertionError("the audit must wait for the running unit");
            } catch (java.util.concurrent.TimeoutException expected) {
                // still blocked: exactly what the lock promises
            }
            releaseUnit.countDown();
            writer.get(10, TimeUnit.SECONDS);
            AuditResponse audit = reader.get(10, TimeUnit.SECONDS);
            assertEquals(200_000L, audit.totalMinor(), "after the unit the total is whole again");
        } finally {
            pool.shutdownNow();
        }
    }
}
