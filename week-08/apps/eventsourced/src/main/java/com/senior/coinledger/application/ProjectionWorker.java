package com.senior.coinledger.application;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * The polling loop of the projector: a daemon thread that repeatedly asks {@link ProjectionService} to run
 * one pass, unless paused, and sleeps {@code pollMillis} between iterations.
 *
 * <p>Designed to be testable without timing: the poll interval is injected, one loop iteration is available
 * as {@link #runOnce()} (no thread, no sleep), and an optional {@link IterationHook} is called after every
 * iteration of the thread so a test can wait for "the loop ran again" instead of sleeping.
 *
 * <p>In {@code manual} mode the composition root never calls {@link #start()}: no thread exists and
 * {@link #pause()} / {@link #resume()} only flip the flag. The thread is started and stopped by the
 * composition root (never in a constructor).
 */
public final class ProjectionWorker {

    /** Longest time {@link #stop()} waits for the thread to end. */
    public static final long STOP_WAIT_MILLIS = 2_000L;

    /** Observer of the loop, for tests and diagnostics. Must not block for long and must not throw. */
    @FunctionalInterface
    public interface IterationHook {
        /**
         * Called on the worker thread after each iteration.
         *
         * @param skippedPaused true when the iteration did nothing because the worker is paused
         * @param result        the pass result, or null when the iteration was skipped or the pass failed
         */
        void onIteration(boolean skippedPaused, StepResult result);
    }

    private final ProjectionService service;
    private final int batch;
    private final long pollMillis;
    private final IterationHook hook;

    private volatile boolean paused;
    private volatile Thread thread;

    /**
     * Held for the length of one pass (pause check plus step). It makes {@link #pause()} exact: once pause()
     * has returned, no pass is running and no later pass can start, so a write that follows the pause can
     * never be projected by a pass that had already passed the flag check.
     */
    private final ReentrantLock passLock = new ReentrantLock();

    private final AtomicLong passes = new AtomicLong();
    private final AtomicLong failures = new AtomicLong();

    /** Worker without an iteration hook. */
    public ProjectionWorker(ProjectionService service, int batch, long pollMillis) {
        this(service, batch, pollMillis, null);
    }

    /**
     * @param service    the projector
     * @param batch      events per pass, at least 1
     * @param pollMillis sleep between iterations, at least 1
     * @param hook       optional observer (may be null)
     */
    public ProjectionWorker(ProjectionService service, int batch, long pollMillis, IterationHook hook) {
        if (batch < 1) {
            throw new IllegalArgumentException("batch must be at least 1");
        }
        if (pollMillis < 1) {
            throw new IllegalArgumentException("pollMillis must be at least 1");
        }
        this.service = service;
        this.batch = batch;
        this.pollMillis = pollMillis;
        this.hook = hook;
    }

    /** Starts the daemon thread; does nothing when it is already running. */
    public synchronized void start() {
        if (thread != null && thread.isAlive()) {
            return;
        }
        Thread created = new Thread(this::loop, "coinledger-projection");
        created.setDaemon(true);
        thread = created;
        created.start();
    }

    /**
     * Interrupts the thread and waits at most {@link #STOP_WAIT_MILLIS} for it to end.
     *
     * @return true when no thread is running afterwards
     */
    public synchronized boolean stop() {
        Thread current = thread;
        if (current == null) {
            return true;
        }
        current.interrupt();
        try {
            current.join(STOP_WAIT_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        boolean ended = !current.isAlive();
        if (ended) {
            thread = null;
        }
        return ended;
    }

    /** True while the thread exists and is alive. */
    public boolean isRunning() {
        Thread current = thread;
        return current != null && current.isAlive();
    }

    /**
     * Stops applying events (the read model becomes visibly stale). A pass already running completes first:
     * this method waits for it, at most {@link #STOP_WAIT_MILLIS} (a long rebuild must not hang the caller), so
     * normally no pass is running and none can start once it has returned.
     */
    public void pause() {
        paused = true;
        try {
            if (passLock.tryLock(STOP_WAIT_MILLIS, TimeUnit.MILLISECONDS)) {
                passLock.unlock();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Resumes applying events. */
    public void resume() {
        paused = false;
    }

    /** Whether the worker is paused. */
    public boolean isPaused() {
        return paused;
    }

    /** Number of passes (not skipped, not failed) run by this worker, including {@link #runOnce()}. */
    public long passes() {
        return passes.get();
    }

    /** Number of passes that threw; the loop survives them and tries again. */
    public long failures() {
        return failures.get();
    }

    /**
     * One loop iteration without thread and sleep: when not paused runs one pass and returns its result;
     * when paused returns null. A failing pass is counted and answers null.
     */
    public StepResult runOnce() {
        passLock.lock();
        try {
            if (paused) {
                return null;
            }
            try {
                StepResult result = service.step(batch);
                passes.incrementAndGet();
                return result;
            } catch (RuntimeException e) {
                failures.incrementAndGet();
                return null;
            }
        } finally {
            passLock.unlock();
        }
    }

    private void loop() {
        while (!Thread.currentThread().isInterrupted()) {
            boolean skipped = paused;
            StepResult result = skipped ? null : runOnce();
            if (hook != null) {
                try {
                    hook.onIteration(skipped, result);
                } catch (RuntimeException ignored) {
                    // an observer must never kill the projector
                }
            }
            try {
                Thread.sleep(pollMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
