package com.senior.pocketbank.infrastructure.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.application.AuditSummary;
import com.senior.pocketbank.application.TransferCommand;
import com.senior.pocketbank.application.TransferResult;

/**
 * Adapter test of the memory persistence under concurrency: one global lock serialises the units of work, so parallel
 * transfers in both directions neither deadlock nor create or destroy money. Threads start together through a barrier; every
 * wait is bounded.
 */
class MemoryConcurrencyAdapterTest {

    private static final int THREADS = 20;

    private static List<TransferResult> runAll(List<Callable<TransferResult>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<TransferResult>> futures = new ArrayList<>();
            for (Callable<TransferResult> task : tasks) {
                futures.add(pool.submit(task));
            }
            List<TransferResult> results = new ArrayList<>();
            for (Future<TransferResult> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @Timeout(60)
    void twentyParallelOppositeTransfersAllSucceedAndKeepTheBooksBalanced() throws Exception {
        MemoryWorld world = new MemoryWorld();
        CyclicBarrier start = new CyclicBarrier(THREADS);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            boolean forward = i < THREADS / 2;
            String key = String.format("par-%s-%02d", forward ? "ab" : "ba", i);
            tasks.add(() -> {
                start.await(20, TimeUnit.SECONDS);
                return world.transferService.transfer(
                        new TransferCommand(key, forward ? "ACC-A" : "ACC-B", forward ? "ACC-B" : "ACC-A", 1_000));
            });
        }
        List<TransferResult> results = runAll(tasks);
        assertEquals(THREADS, results.size());
        for (TransferResult result : results) {
            assertFalse(result.replayed());
        }
        assertEquals(100_000, world.accounts.findById("ACC-A").orElseThrow().balanceMinor());
        assertEquals(100_000, world.accounts.findById("ACC-B").orElseThrow().balanceMinor());
        AuditSummary audit = world.auditService.summary();
        assertTrue(audit.balanced());
        assertEquals(THREADS, audit.transfers());
        assertEquals(2L * THREADS, audit.ledgerEntries());
    }

    @Test
    @Timeout(60)
    void parallelRequestsWithTheSameKeyMoveMoneyExactlyOnce() throws Exception {
        MemoryWorld world = new MemoryWorld();
        int callers = 8;
        CyclicBarrier start = new CyclicBarrier(callers);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < callers; i++) {
            tasks.add(() -> {
                start.await(20, TimeUnit.SECONDS);
                return world.transferService.transfer(new TransferCommand("same-key-0001", "ACC-A", "ACC-B", 10_000));
            });
        }
        List<TransferResult> results = runAll(tasks);
        long created = results.stream().filter(r -> !r.replayed()).count();
        long replays = results.stream().filter(TransferResult::replayed).count();
        assertEquals(1, created, "exactly one request executed the transfer");
        assertEquals(callers - 1, replays, "all others were answered as replays");
        assertEquals(90_000, world.accounts.findById("ACC-A").orElseThrow().balanceMinor());
        assertEquals(110_000, world.accounts.findById("ACC-B").orElseThrow().balanceMinor());
        assertEquals(1, world.auditService.summary().transfers());
    }

    @Test
    @Timeout(60)
    void anAuditRunningDuringTransfersAlwaysSeesBalancedBooks() throws Exception {
        MemoryWorld world = new MemoryWorld();
        CyclicBarrier start = new CyclicBarrier(THREADS + 1);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            boolean forward = i % 2 == 0;
            String key = String.format("aud-%02d-key", i);
            tasks.add(() -> {
                start.await(20, TimeUnit.SECONDS);
                return world.transferService.transfer(
                        new TransferCommand(key, forward ? "ACC-A" : "ACC-B", forward ? "ACC-B" : "ACC-A", 500));
            });
        }
        ExecutorService auditor = Executors.newSingleThreadExecutor();
        try {
            Future<Boolean> allBalanced = auditor.submit(() -> {
                start.await(20, TimeUnit.SECONDS);
                boolean balanced = true;
                for (int i = 0; i < 50; i++) {
                    balanced &= world.auditService.summary().balanced();
                }
                return balanced;
            });
            runAll(tasks);
            assertTrue(allBalanced.get(30, TimeUnit.SECONDS), "a read-only unit of work never sees a half-applied transfer");
        } finally {
            auditor.shutdownNow();
        }
    }
}
