package com.senior.parcelpath.courier;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Counters of the courier simulator, all lock free ({@link AtomicLong}). GENERATED / NOT EXECUTED.
 *
 * <p>Only ETA requests that passed validation are counted: {@code requests} is incremented when the handler starts
 * (before the artificial delay), {@code completed} when the response was written and the exchange closed without an
 * {@link java.io.IOException}, {@code aborted} when the write or the close raised one (the client had gone), and
 * {@code inFlight} is the number of handlers currently inside the delay or the write. {@code maxInFlight} is the
 * high-water mark of {@code inFlight} since the last reset: it is the number the thread-model scenarios read to see how
 * many courier calls the tracking runtime really issued at the same time.
 *
 * <p>{@code lastDeadlineHeaderMs} records the {@code X-Deadline-Ms} request header of the most recent ETA request
 * ({@code -1} when it was absent or not a non-negative number). The simulator only records it, it never obeys it
 * (known limitation 15).
 */
final class CourierStats {

    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong completed = new AtomicLong();
    private final AtomicLong aborted = new AtomicLong();
    private final AtomicLong inFlight = new AtomicLong();
    private final AtomicLong maxInFlight = new AtomicLong();
    private final AtomicLong defaultDelayMs;
    private final AtomicLong lastDeadlineHeaderMs = new AtomicLong(-1);

    CourierStats(long defaultDelayMs) {
        this.defaultDelayMs = new AtomicLong(defaultDelayMs);
    }

    /** Called when an ETA handler starts: counts the request, records the deadline header and raises inFlight. */
    void requestStarted(long deadlineHeaderMs) {
        requests.incrementAndGet();
        lastDeadlineHeaderMs.set(deadlineHeaderMs);
        long now = inFlight.incrementAndGet();
        maxInFlight.accumulateAndGet(now, Math::max);
    }

    /** Called when the response was written and the exchange closed successfully. */
    void completed() {
        completed.incrementAndGet();
    }

    /** Called when writing or closing raised an IOException (the client disconnected before the answer). */
    void aborted() {
        aborted.incrementAndGet();
    }

    /** Called in a finally block of every handler that called {@link #requestStarted(long)}. */
    void requestFinished() {
        inFlight.decrementAndGet();
    }

    long defaultDelayMs() {
        return defaultDelayMs.get();
    }

    void setDefaultDelayMs(long value) {
        defaultDelayMs.set(value);
    }

    /**
     * Clears the counters. The default delay is configuration, not a counter, and stays. {@code maxInFlight} restarts
     * at the number of handlers that are in flight right now so that it never drops below {@code inFlight}.
     */
    void reset() {
        requests.set(0);
        completed.set(0);
        aborted.set(0);
        lastDeadlineHeaderMs.set(-1);
        maxInFlight.set(inFlight.get());
    }

    /** Single-level JSON object exactly as in brief 3.3. */
    String toJson() {
        return "{\"requests\":" + requests.get()
                + ",\"completed\":" + completed.get()
                + ",\"aborted\":" + aborted.get()
                + ",\"inFlight\":" + inFlight.get()
                + ",\"maxInFlight\":" + maxInFlight.get()
                + ",\"defaultDelayMs\":" + defaultDelayMs.get()
                + ",\"lastDeadlineHeaderMs\":" + lastDeadlineHeaderMs.get()
                + "}";
    }
}
