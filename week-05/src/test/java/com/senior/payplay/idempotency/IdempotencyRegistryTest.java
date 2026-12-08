package com.senior.payplay.idempotency;

import com.senior.payplay.domain.PayPlayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdempotencyRegistryTest {

    @Test
    void firstClaimIsFreshAndTheSecondIsADuplicateWithTheSameFingerprint() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        IdempotencyRegistry.Claim first = registry.claim("pay", "key-0000001", "fp-A");
        IdempotencyRegistry.Claim second = registry.claim("pay", "key-0000001", "fp-A");
        assertTrue(first.fresh());
        assertTrue(first.fingerprintMatches());
        assertFalse(second.fresh());
        assertTrue(second.fingerprintMatches());
        assertEquals(1, registry.size());
    }

    @Test
    void duplicateWithAnotherFingerprintIsFlaggedAndStillNotFresh() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp-A");
        IdempotencyRegistry.Claim other = registry.claim("pay", "key-0000001", "fp-B");
        assertFalse(other.fresh());
        assertFalse(other.fingerprintMatches());
    }

    @Test
    void sameKeyInAnotherScopeIsAnIndependentClaim() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        assertTrue(registry.claim("pay", "key-0000001", "fp").fresh());
        assertTrue(registry.claim("refund", "key-0000001", "fp").fresh());
        assertEquals(2, registry.size());
    }

    @Test
    void awaitResourceIdReturnsImmediatelyAfterComplete() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        registry.complete("pay", "key-0000001", "PAY-000001");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        assertEquals("PAY-000001", dup.awaitResourceId(0));
    }

    @Test
    @Timeout(10)
    void awaitResourceIdCompletesWhenAnotherThreadCompletes() throws Exception {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            CountDownLatch waiting = new CountDownLatch(1);
            Future<String> result = pool.submit(() -> {
                waiting.countDown();
                return dup.awaitResourceId(8_000);
            });
            assertTrue(waiting.await(5, TimeUnit.SECONDS));
            registry.complete("pay", "key-0000001", "PAY-000007");
            assertEquals("PAY-000007", result.get(5, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void awaitResourceIdTimesOutWith503RequestInProgress() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        PayPlayException ex = assertThrows(PayPlayException.class, () -> dup.awaitResourceId(20));
        assertEquals(503, ex.httpStatus());
        assertEquals("request_in_progress", ex.code());
        assertEquals(1, registry.size(), "a timeout of a waiter does not touch the entry");
    }

    @Test
    @Timeout(10)
    void abandonReleasesWaitersWith409AndFreesTheKey() throws Exception {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        int waiters = 4;
        ExecutorService pool = Executors.newFixedThreadPool(waiters);
        try {
            CountDownLatch waiting = new CountDownLatch(waiters);
            List<Future<PayPlayException>> results = new ArrayList<>();
            for (int i = 0; i < waiters; i++) {
                IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
                results.add(pool.submit(() -> {
                    waiting.countDown();
                    return assertThrows(PayPlayException.class, () -> dup.awaitResourceId(8_000));
                }));
            }
            assertTrue(waiting.await(5, TimeUnit.SECONDS));
            registry.abandon("pay", "key-0000001");
            for (Future<PayPlayException> f : results) {
                PayPlayException ex = f.get(5, TimeUnit.SECONDS);
                assertEquals(409, ex.httpStatus());
                assertEquals("idempotency_abandoned", ex.code());
            }
            assertEquals(0, registry.size());
            assertTrue(registry.claim("pay", "key-0000001", "fp").fresh(), "the same key may be retried");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void abandonAfterCompleteKeepsTheEntry() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        registry.complete("pay", "key-0000001", "PAY-000001");
        registry.abandon("pay", "key-0000001");
        assertEquals(1, registry.size());
        assertEquals("PAY-000001", registry.claim("pay", "key-0000001", "fp").awaitResourceId(0));
    }

    @Test
    void completeAndAbandonOfUnknownKeysAreNoOps() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.complete("pay", "never-claimed", "PAY-000001");
        registry.abandon("pay", "never-claimed");
        assertEquals(0, registry.size());
    }

    @Test
    void secondCompleteDoesNotOverwriteTheFirstResourceId() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        registry.complete("pay", "key-0000001", "PAY-000001");
        registry.complete("pay", "key-0000001", "PAY-000002");
        assertEquals("PAY-000001", registry.claim("pay", "key-0000001", "fp").awaitResourceId(0));
    }

    @Test
    void clearEmptiesTheRegistryAndReleasesPendingWaiters() {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        registry.claim("pay", "key-0000001", "fp");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        registry.clear();
        assertEquals(0, registry.size());
        PayPlayException ex = assertThrows(PayPlayException.class, () -> dup.awaitResourceId(1_000));
        assertEquals("idempotency_abandoned", ex.code());
        assertTrue(registry.claim("pay", "key-0000001", "fp").fresh());
    }

    @Test
    @Timeout(30)
    void thirtyTwoThreadClaimRaceGivesExactlyOneFreshClaim() throws Exception {
        IdempotencyRegistry registry = new IdempotencyRegistry();
        int threads = 32;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch ready = new CountDownLatch(threads);
            CountDownLatch go = new CountDownLatch(1);
            AtomicInteger fresh = new AtomicInteger();
            AtomicInteger matching = new AtomicInteger();
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    IdempotencyRegistry.Claim claim = registry.claim("pay", "race-key-001", "fp");
                    if (claim.fresh()) {
                        fresh.incrementAndGet();
                        registry.complete("pay", "race-key-001", "PAY-000042");
                    }
                    if (claim.fingerprintMatches()) {
                        matching.incrementAndGet();
                    }
                    return claim.awaitResourceId(10_000);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            go.countDown();
            for (Future<String> f : results) {
                assertEquals("PAY-000042", f.get(15, TimeUnit.SECONDS));
            }
            assertEquals(1, fresh.get());
            assertEquals(threads, matching.get());
            assertEquals(1, registry.size());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void claimFutureIsCompletedByTheCreatorEvenWhenItFailsInAFinally() {
        // The documented creator discipline: complete or abandon in a finally, never leave waiters hanging.
        IdempotencyRegistry registry = new IdempotencyRegistry();
        IdempotencyRegistry.Claim mine = registry.claim("pay", "key-0000001", "fp");
        IdempotencyRegistry.Claim dup = registry.claim("pay", "key-0000001", "fp");
        assertTrue(mine.fresh());
        CompletableFuture<Void> creator = CompletableFuture.runAsync(() -> {
            boolean created = false;
            try {
                throw new IllegalStateException("creation failed");
            } finally {
                if (created) {
                    registry.complete("pay", "key-0000001", "PAY-000001");
                } else {
                    registry.abandon("pay", "key-0000001");
                }
            }
        });
        assertThrows(java.util.concurrent.CompletionException.class, creator::join);
        PayPlayException ex = assertThrows(PayPlayException.class, () -> dup.awaitResourceId(2_000));
        assertEquals("idempotency_abandoned", ex.code());
    }
}
