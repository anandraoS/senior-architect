package com.senior.phonerush.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Pure unit tests of the thread-local request context (no Spring). {@code RequestContext.set} and {@code clear} are
 * package-private, which is why this class lives in the same package name as the production class. Every test binds the
 * context on the test thread and clears it afterwards so no test leaks into another.
 */
@Timeout(30)
class RequestContextTest {

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        RequestContext.clear();
        executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "context-test");
            thread.setDaemon(true);
            return thread;
        });
    }

    @AfterEach
    void tearDown() {
        RequestContext.clear();
        executor.shutdownNow();
    }

    @Test
    void wrapPropagatesTheRequestIdToAnotherThread() throws Exception {
        RequestContext.set(RequestContext.of("req-wrapped-1", 0));
        AtomicReference<String> seen = new AtomicReference<>();
        Runnable wrapped = RequestContext.wrap(() -> seen.set(RequestContext.currentRequestId()));
        executor.submit(wrapped).get(5, TimeUnit.SECONDS);
        assertEquals("req-wrapped-1", seen.get());
    }

    @Test
    void anUnwrappedTaskOnAnotherThreadSeesNone() throws Exception {
        RequestContext.set(RequestContext.of("req-naive-1", 0));
        AtomicReference<String> seen = new AtomicReference<>();
        executor.submit(() -> seen.set(RequestContext.currentRequestId())).get(5, TimeUnit.SECONDS);
        assertEquals("none", seen.get());
        assertEquals("req-naive-1", RequestContext.currentRequestId());
    }

    @Test
    void wrapSupplierReturnsTheValueComputedUnderTheCapturedContext() throws Exception {
        RequestContext.set(RequestContext.of("req-supplier-1", 0));
        Supplier<String> wrapped = RequestContext.wrapSupplier(RequestContext::currentRequestId);
        String viaExecutor = executor.submit(wrapped::get).get(5, TimeUnit.SECONDS);
        assertEquals("req-supplier-1", viaExecutor);
        String naive = executor.submit(RequestContext::currentRequestId).get(5, TimeUnit.SECONDS);
        assertEquals("none", naive);
    }

    @Test
    void wrapRestoresTheContextThatWasBoundOnTheRunningThread() throws Exception {
        RequestContext.set(RequestContext.of("inner", 0));
        Runnable wrapped = RequestContext.wrap(() -> { });
        AtomicReference<String> insideTask = new AtomicReference<>();
        Runnable probe = RequestContext.wrap(() -> insideTask.set(RequestContext.currentRequestId()));
        RequestContext.set(RequestContext.of("outer", 0));
        AtomicReference<String> before = new AtomicReference<>();
        AtomicReference<String> after = new AtomicReference<>();
        executor.submit(() -> {
            RequestContext.set(RequestContext.of("worker-own", 0));
            before.set(RequestContext.currentRequestId());
            wrapped.run();
            probe.run();
            after.set(RequestContext.currentRequestId());
            RequestContext.clear();
        }).get(5, TimeUnit.SECONDS);
        assertEquals("worker-own", before.get());
        assertEquals("inner", insideTask.get());
        assertEquals("worker-own", after.get());
        assertEquals("outer", RequestContext.currentRequestId());
    }

    @Test
    void aTinyDeadlineEventuallyMakesRequireTimeThrow504() throws Exception {
        RequestContext.set(RequestContext.of("req-deadline-1", 20));
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        ApiException thrown = null;
        while (thrown == null) {
            try {
                RequestContext.requireTime();
            } catch (ApiException e) {
                thrown = e;
            }
            if (thrown == null) {
                if (System.nanoTime() > limit) {
                    fail("requireTime did not throw within the 2 s safety limit");
                }
                Thread.sleep(2);
            }
        }
        assertEquals(504, thrown.status());
        assertEquals("deadline_exceeded", thrown.code());
        assertEquals(0L, RequestContext.remainingMs());
    }

    @Test
    void remainingMsIsBoundedByTheDeadlineAndDecreasesNeverBelowZero() {
        RequestContext.set(RequestContext.of("req-remaining-1", 5000));
        long first = RequestContext.remainingMs();
        assertTrue(first > 0 && first <= 5000, "remaining " + first);
        long second = RequestContext.remainingMs();
        assertTrue(second <= first, "remaining must not grow: " + first + " then " + second);
    }

    @Test
    void aContextWithoutADeadlineHasUnlimitedTime() {
        RequestContext.set(RequestContext.of("req-nodeadline-1", 0));
        assertEquals(Long.MAX_VALUE, RequestContext.remainingMs());
        RequestContext.requireTime();
        RequestContext.set(RequestContext.of("req-nodeadline-2", -3));
        assertEquals(Long.MAX_VALUE, RequestContext.remainingMs());
        RequestContext.requireTime();
    }

    @Test
    void clearingLeavesNoContextBehind() {
        RequestContext.set(RequestContext.of("req-clear-1", 1000));
        assertNotNull(RequestContext.current());
        assertEquals("req-clear-1", RequestContext.current().requestId());
        RequestContext.clear();
        assertNull(RequestContext.current());
        assertEquals("none", RequestContext.currentRequestId());
        assertEquals(Long.MAX_VALUE, RequestContext.remainingMs());
        RequestContext.requireTime();
    }
}
