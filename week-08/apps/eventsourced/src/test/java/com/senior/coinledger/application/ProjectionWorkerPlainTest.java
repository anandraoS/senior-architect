package com.senior.coinledger.application;

import com.senior.coinledger.projectiontest.ProjectionRig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain tests of the polling loop. Nothing here depends on timing: one loop iteration can be run without a
 * thread ({@code runOnce}), and the threaded tests wait on the worker's own iteration hook with a bounded
 * wait instead of sleeping.
 */
class ProjectionWorkerPlainTest {

    private static final long POLL_MILLIS = 2L;
    private static final long WAIT_SECONDS = 10L;

    /** One observed iteration of the worker thread. */
    private record Tick(boolean skippedPaused, StepResult result) {
    }

    private final ProjectionRig rig = new ProjectionRig();
    private final LinkedBlockingQueue<Tick> ticks = new LinkedBlockingQueue<>();
    private final ProjectionWorker worker =
            new ProjectionWorker(rig.projection, 10, POLL_MILLIS, (skipped, result) -> ticks.add(new Tick(skipped, result)));

    @AfterEach
    void stopWorker() {
        // never leave a thread behind, whatever the test did
        worker.stop();
    }

    /** Waits (bounded) for a tick that matches; every tick before it is consumed. */
    private Tick awaitTick(Predicate<Tick> wanted) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        while (true) {
            long left = deadline - System.nanoTime();
            assertTrue(left > 0, "timed out waiting for a worker iteration");
            Tick tick = ticks.poll(left, TimeUnit.NANOSECONDS);
            if (tick != null && wanted.test(tick)) {
                return tick;
            }
        }
    }

    @Test
    void constructorRefusesNonPositiveBatchAndPollInterval() {
        assertThrows(IllegalArgumentException.class, () -> new ProjectionWorker(rig.projection, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new ProjectionWorker(rig.projection, 10, 0));
    }

    @Test
    void runOnceProjectsWithoutAThread() {
        rig.events.putEarned("M1", 100, "A");

        StepResult result = worker.runOnce();

        assertNotNull(result);
        assertEquals(1L, result.applied());
        assertEquals(100L, rig.readModel.wallet("M1").orElseThrow().balance());
        assertEquals(1L, worker.passes());
        assertFalse(worker.isRunning());
    }

    @Test
    void runOnceWhilePausedDoesNothingUntilResumed() {
        rig.events.putEarned("M1", 100, "A");
        worker.pause();

        assertNull(worker.runOnce());
        assertTrue(rig.readModel.wallet("M1").isEmpty());
        assertEquals(0L, worker.passes());

        worker.resume();
        StepResult result = worker.runOnce();

        assertNotNull(result);
        assertEquals(1L, result.applied());
        assertEquals(1L, worker.passes());
    }

    @Test
    void aFailingPassIsCountedAndTheNextOneSucceeds() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.failNextReads(1);

        assertNull(worker.runOnce());
        assertEquals(1L, worker.failures());
        assertEquals(0L, worker.passes());

        StepResult result = worker.runOnce();
        assertNotNull(result);
        assertEquals(1L, result.applied());
        assertEquals(1L, worker.failures());
        assertEquals(1L, worker.passes());
    }

    @Test
    void pauseAndResumeOnlyFlipTheFlagWhenNoThreadExists() {
        // manual mode: the composition root never starts the worker
        assertFalse(worker.isRunning());
        assertFalse(worker.isPaused());

        worker.pause();
        assertTrue(worker.isPaused());
        worker.resume();
        assertFalse(worker.isPaused());

        assertFalse(worker.isRunning());
        assertTrue(worker.stop());
    }

    @Test
    @Timeout(30)
    void theThreadProjectsEventsAndStopEndsIt() throws Exception {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");

        worker.start();
        assertTrue(worker.isRunning());
        Tick applied = awaitTick(t -> t.result() != null && t.result().applied() > 0);
        assertFalse(applied.skippedPaused());
        assertEquals(70L, rig.readModel.wallet("M1").orElseThrow().balance());

        assertTrue(worker.stop());
        assertFalse(worker.isRunning());

        // the thread is joined: nothing can tick any more, so this check is deterministic
        ticks.clear();
        rig.events.putEarned("M1", 1, "C");
        assertTrue(ticks.isEmpty());
        assertEquals(2, rig.readModel.wallet("M1").orElseThrow().lastVersion());
    }

    @Test
    @Timeout(30)
    void pauseKeepsTheReadModelStaleUntilResume() throws Exception {
        worker.start();
        worker.pause();
        // the first iteration that STARTED after pause() proves the loop has seen the flag
        awaitTick(Tick::skippedPaused);

        rig.events.putEarned("M1", 100, "A");
        for (int i = 0; i < 3; i++) {
            awaitTick(Tick::skippedPaused);
        }
        assertTrue(rig.readModel.wallet("M1").isEmpty());
        assertEquals(0L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));

        worker.resume();
        awaitTick(t -> t.result() != null && t.result().applied() > 0);

        assertEquals(100L, rig.readModel.wallet("M1").orElseThrow().balance());
        assertEquals(1L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
    }

    @Test
    @Timeout(30)
    void aFailingPassDoesNotKillTheLoop() throws Exception {
        rig.events.putEarned("M1", 100, "A");
        rig.events.failNextReads(2);

        worker.start();
        awaitTick(t -> t.result() != null && t.result().applied() > 0);

        assertTrue(worker.failures() >= 2L);
        assertEquals(100L, rig.readModel.wallet("M1").orElseThrow().balance());
    }

    @Test
    @Timeout(30)
    void aThrowingHookDoesNotKillTheLoop() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        LinkedBlockingQueue<Boolean> later = new LinkedBlockingQueue<>();
        ProjectionWorker flaky = new ProjectionWorker(rig.projection, 10, POLL_MILLIS, (skipped, result) -> {
            if (calls.incrementAndGet() == 1) {
                throw new IllegalStateException("observer failure");
            }
            later.add(Boolean.TRUE);
        });
        try {
            flaky.start();
            assertNotNull(later.poll(WAIT_SECONDS, TimeUnit.SECONDS), "the loop stopped after the hook failure");
            assertTrue(flaky.isRunning());
        } finally {
            assertTrue(flaky.stop());
        }
    }

    @Test
    @Timeout(30)
    void startingTwiceKeepsOneThreadAndOneStopEndsIt() throws Exception {
        worker.start();
        worker.start();
        awaitTick(t -> true);

        assertTrue(worker.stop());
        assertFalse(worker.isRunning());

        // a second, orphaned thread would still be ticking: give it a short bounded chance to show up
        ticks.clear();
        assertNull(ticks.poll(100, TimeUnit.MILLISECONDS));
    }

    @Test
    @Timeout(30)
    void aStoppedWorkerCanBeStartedAgain() throws Exception {
        worker.start();
        awaitTick(t -> true);
        assertTrue(worker.stop());

        rig.events.putEarned("M1", 7, "A");
        worker.start();
        awaitTick(t -> t.result() != null && t.result().applied() > 0);

        assertEquals(7L, rig.readModel.wallet("M1").orElseThrow().balance());
        assertTrue(worker.stop());
    }

    @Test
    @Timeout(30)
    void pauseWaitsForAPassThatIsAlreadyRunningAndNoLaterPassStarts() throws Exception {
        rig.events.putEarned("M1", 100, "A");
        CountDownLatch inPass = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        rig.events.onReadAfter(() -> {
            inPass.countDown();
            try {
                release.await(WAIT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<StepResult> passTask = worker::runOnce;
            Future<StepResult> pass = pool.submit(passTask);
            assertTrue(inPass.await(WAIT_SECONDS, TimeUnit.SECONDS), "the pass did not start");

            Runnable pauseTask = worker::pause;
            Future<?> pause = pool.submit(pauseTask);
            // pause() is waiting for the running pass: it cannot have returned yet (a negative, bounded check)
            assertThrows(TimeoutException.class, () -> pause.get(100, TimeUnit.MILLISECONDS));
            assertTrue(worker.isPaused(), "the flag is set at once, so no later pass can start");

            release.countDown();
            pause.get(WAIT_SECONDS, TimeUnit.SECONDS);
            StepResult result = pass.get(WAIT_SECONDS, TimeUnit.SECONDS);
            assertNotNull(result);
            assertEquals(1L, result.applied());

            // after pause() has returned, a write can no longer be projected by the worker
            rig.events.onReadAfter(null);
            rig.events.putEarned("M1", 5, "B");
            assertNull(worker.runOnce());
            assertEquals(1, rig.readModel.wallet("M1").orElseThrow().lastVersion());
        } finally {
            release.countDown();
            rig.events.onReadAfter(null);
            pool.shutdownNow();
        }
    }

    @Test
    void stopWithoutStartReportsStopped() {
        assertTrue(worker.stop());
        assertTrue(worker.stop());
    }
}
