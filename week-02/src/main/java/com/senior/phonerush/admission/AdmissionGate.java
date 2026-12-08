package com.senior.phonerush.admission;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;

import com.senior.phonerush.api.ApiException;

/**
 * One admission lane: a counting semaphore plus a bounded waiting room. In BOUNDED mode a caller that cannot get a permit
 * immediately waits only if fewer than {@code maxQueue} callers already wait, and for at most {@code maxWaitMs} (or the
 * caller's remaining deadline, whichever is smaller); otherwise it is shed with 503 {@code admission_rejected}. This turns
 * overload into fast, explicit rejections instead of unbounded queues. UNBOUNDED mode (lab only) admits everyone and exists
 * to show what happens without the gate.
 *
 * <p>The semaphore is fair, so waiters are served roughly in arrival order, but no strict first-in-first-out guarantee is
 * promised to clients (a request that finds a free permit is admitted without queueing). The gate holds no database
 * connection: it limits how many requests may try to use one, and HikariCP independently bounds the connections.
 */
public final class AdmissionGate {

    /** Whether the gate limits anything. */
    public enum Mode { BOUNDED, UNBOUNDED }

    /** Immutable view of the counters, for {@code /admin/stats}. */
    public record Stats(
            String lane, String mode, int maxConcurrent, int maxQueue, long maxWaitMs,
            int inflight, int waiting, int peakWaiting,
            long admitted, long rejectedQueueFull, long rejectedWaitTimeout) {
    }

    private final String lane;
    private final Mode mode;
    private final int maxConcurrent;
    private final int maxQueue;
    private final long maxWaitMs;
    private final Semaphore permits;
    private final AtomicInteger waiting = new AtomicInteger();
    private final AtomicInteger inflight = new AtomicInteger();
    private final AtomicInteger peakWaiting = new AtomicInteger();
    private final LongAdder admitted = new LongAdder();
    private final LongAdder rejectedQueueFull = new LongAdder();
    private final LongAdder rejectedWaitTimeout = new LongAdder();

    public AdmissionGate(String lane, Mode mode, int maxConcurrent, int maxQueue, long maxWaitMs) {
        if (maxConcurrent < 1 || maxQueue < 0 || maxWaitMs < 0) {
            throw new IllegalArgumentException("lane " + lane + ": maxConcurrent >= 1, maxQueue >= 0, maxWaitMs >= 0 required");
        }
        this.lane = lane;
        this.mode = mode;
        this.maxConcurrent = maxConcurrent;
        this.maxQueue = maxQueue;
        this.maxWaitMs = maxWaitMs;
        this.permits = new Semaphore(maxConcurrent, true);
    }

    /**
     * Runs {@code work} when admitted.
     *
     * @param remainingDeadlineMs milliseconds the caller still has; {@code Long.MAX_VALUE} means no deadline
     * @throws ApiException 503 admission_rejected when shed, 504 deadline_exceeded when the deadline is already spent
     */
    public <T> T execute(long remainingDeadlineMs, Supplier<T> work) {
        if (remainingDeadlineMs <= 0) {
            throw new ApiException(504, "deadline_exceeded", "request deadline already exceeded");
        }
        if (mode == Mode.UNBOUNDED) {
            admitted.increment();
            return runCounted(work);
        }
        if (!permits.tryAcquire()) {
            awaitPermit(remainingDeadlineMs);
        }
        try {
            admitted.increment();
            return runCounted(work);
        } finally {
            permits.release();
        }
    }

    private void awaitPermit(long remainingDeadlineMs) {
        int queued = waiting.incrementAndGet();
        try {
            if (queued > maxQueue) {
                rejectedQueueFull.increment();
                throw shed("queue full on lane " + lane);
            }
            peakWaiting.accumulateAndGet(queued, Math::max);
            long waitMs = Math.min(maxWaitMs, remainingDeadlineMs);
            boolean acquired;
            try {
                acquired = permits.tryAcquire(waitMs, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ApiException(503, "admission_rejected", "interrupted while waiting on lane " + lane, 1);
            }
            if (!acquired) {
                rejectedWaitTimeout.increment();
                throw shed("wait timed out on lane " + lane);
            }
        } finally {
            waiting.decrementAndGet();
        }
    }

    private <T> T runCounted(Supplier<T> work) {
        inflight.incrementAndGet();
        try {
            return work.get();
        } finally {
            inflight.decrementAndGet();
        }
    }

    private static ApiException shed(String reason) {
        return new ApiException(503, "admission_rejected", "server is busy: " + reason, 1);
    }

    public Stats stats() {
        return new Stats(lane, mode.name().toLowerCase(java.util.Locale.ROOT), maxConcurrent, maxQueue, maxWaitMs,
                inflight.get(), waiting.get(), peakWaiting.get(),
                admitted.sum(), rejectedQueueFull.sum(), rejectedWaitTimeout.sum());
    }
}
