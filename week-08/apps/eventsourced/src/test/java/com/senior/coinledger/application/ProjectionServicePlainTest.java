package com.senior.coinledger.application;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.projectiontest.ProjectionRig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain tests of the projector: ordered application, checkpoint, duplicates, out-of-order holding and
 * draining, upcasting, rebuild, counters, failure behaviour. Driven only through step/deliver/rebuild: no
 * thread timing, no Spring, no database.
 */
class ProjectionServicePlainTest {

    private final ProjectionRig rig = new ProjectionRig();

    private WalletView wallet(String member) {
        return rig.readModel.wallet(member).orElseThrow();
    }

    @Test
    void stepAppliesEventsInOrderAndAdvancesTheCheckpoint() {
        rig.events.putEarned("M1", 100, "WELCOME");
        rig.events.putRedeemed("M1", 30, "COFFEE");

        StepResult result = rig.projection.step(100);

        assertEquals(2L, result.applied());
        assertEquals(0L, result.heldOutOfOrder());
        assertEquals(0L, result.duplicatesIgnored());
        assertEquals(2L, result.checkpoint());
        assertEquals(2L, result.headPosition());
        assertEquals(2L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(70L, wallet("M1").balance());
        assertEquals(2, wallet("M1").lastVersion());

        List<HistoryEntry> history = rig.readModel.history("M1");
        assertEquals(2, history.size());
        assertEquals(1, history.get(0).version());
        assertEquals("EV-000001", history.get(0).eventId());
        assertEquals("PointsEarned", history.get(0).type());
        assertEquals(100L, history.get(0).points());
        assertEquals("WELCOME", history.get(0).reason());
        assertEquals(100L, history.get(0).balanceAfter());
        assertEquals("PointsRedeemed", history.get(1).type());
        assertEquals(30L, history.get(1).points());
        assertEquals(70L, history.get(1).balanceAfter());
        // recordedAt is copied from the stored event; only check that it parses.
        Instant.parse(history.get(1).recordedAt());
    }

    @Test
    void stepOnAnEmptyStoreDoesNothing() {
        StepResult result = rig.projection.step(10);

        assertEquals(0L, result.applied());
        assertEquals(0L, result.checkpoint());
        assertEquals(0L, result.headPosition());
        assertTrue(rig.readModel.wallet("M1").isEmpty());
    }

    @Test
    void stepRespectsMaxAndContinuesFromTheCheckpoint() {
        rig.events.putEarned("M1", 10, "A");
        rig.events.putEarned("M1", 10, "B");
        rig.events.putEarned("M1", 10, "C");

        StepResult first = rig.projection.step(2);
        assertEquals(2L, first.applied());
        assertEquals(2L, first.checkpoint());
        assertEquals(3L, first.headPosition());

        StepResult second = rig.projection.step(2);
        assertEquals(1L, second.applied());
        assertEquals(3L, second.checkpoint());

        StepResult third = rig.projection.step(2);
        assertEquals(0L, third.applied());
        assertEquals(3L, third.checkpoint());
        assertEquals(30L, wallet("M1").balance());
    }

    @Test
    void interleavedMembersAreProjectedIndependently() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putEarned("M2", 5, "B");
        rig.events.putRedeemed("M1", 40, "C");
        rig.events.putEarned("M2", 7, "D");

        StepResult result = rig.projection.step(100);

        assertEquals(4L, result.applied());
        assertEquals(60L, wallet("M1").balance());
        assertEquals(2, wallet("M1").lastVersion());
        assertEquals(12L, wallet("M2").balance());
        assertEquals(2, wallet("M2").lastVersion());
    }

    @Test
    void deliveringTheSameEventTwiceIsIgnoredTheSecondTime() {
        StoredEvent first = rig.events.putEarned("M1", 100, "A");

        assertEquals(DeliveryOutcome.APPLIED, rig.projection.deliver(first));
        assertEquals(DeliveryOutcome.DUPLICATE_IGNORED, rig.projection.deliver(first));

        assertEquals(100L, wallet("M1").balance());
        assertEquals(1, rig.readModel.history("M1").size());
        // the duplicate never reached the store: the primary key was not even asked
        assertEquals(1, rig.readModel.appendCalls());
        ProjectionStatus status = rig.projection.status("manual", false);
        assertEquals(1L, status.applied());
        assertEquals(1L, status.duplicatesIgnored());
    }

    @Test
    void anEventThatSkipsAheadIsHeldAndAppliedWhenItsPredecessorsArrive() {
        StoredEvent e1 = rig.events.putEarned("M1", 100, "A");
        StoredEvent e2 = rig.events.putRedeemed("M1", 30, "B");
        StoredEvent e3 = rig.events.putEarned("M1", 5, "C");

        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e3));
        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e2));
        assertEquals(2, rig.projection.heldNow());
        assertTrue(rig.readModel.wallet("M1").isEmpty());

        // The first event makes the held ones next in line: all three are applied by ONE delivery.
        assertEquals(DeliveryOutcome.APPLIED, rig.projection.deliver(e1));

        assertEquals(0, rig.projection.heldNow());
        assertEquals(3, wallet("M1").lastVersion());
        assertEquals(75L, wallet("M1").balance());
        List<HistoryEntry> history = rig.readModel.history("M1");
        assertEquals(3, history.size());
        assertEquals(100L, history.get(0).balanceAfter());
        assertEquals(70L, history.get(1).balanceAfter());
        assertEquals(75L, history.get(2).balanceAfter());
        ProjectionStatus status = rig.projection.status("manual", true);
        assertEquals(3L, status.applied());
        assertEquals(2L, status.outOfOrderHeld());
    }

    @Test
    void theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate() {
        StoredEvent e1 = rig.events.putEarned("M1", 100, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 20, "B");
        StoredEvent e3 = rig.events.putRedeemed("M1", 10, "C");

        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e3));
        assertEquals(DeliveryOutcome.APPLIED, rig.projection.deliver(e1));
        assertEquals(DeliveryOutcome.APPLIED, rig.projection.deliver(e2));
        assertEquals(DeliveryOutcome.DUPLICATE_IGNORED, rig.projection.deliver(e1));

        ProjectionStatus status = rig.projection.status("auto", true);
        assertEquals(1L, status.duplicatesIgnored());
        assertEquals(1L, status.outOfOrderHeld());
        assertEquals(3L, status.applied());
        assertEquals(0, status.heldNow());
        assertEquals(110L, wallet("M1").balance());
        assertEquals(3, wallet("M1").lastVersion());
    }

    @Test
    void holdingTheSameEventTwiceCountsTheSecondTimeAsDuplicate() {
        rig.events.putEarned("M1", 1, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 2, "B");

        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e2));
        assertEquals(DeliveryOutcome.DUPLICATE_IGNORED, rig.projection.deliver(e2));

        assertEquals(1, rig.projection.heldNow());
        assertEquals(1L, rig.projection.status("auto", false).outOfOrderHeld());
    }

    @Test
    void aHeldEventDrainedByTheInjectIsIgnoredWhenThePollerDeliversItLater() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putEarned("M1", 20, "B");
        StoredEvent e3 = rig.events.putEarned("M1", 3, "C");

        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e3));

        StepResult result = rig.projection.step(10);

        // e1 applied, e2 applied (drains e3), then the poller reaches e3 and finds it already applied.
        assertEquals(3L, result.applied());
        assertEquals(1L, result.duplicatesIgnored());
        assertEquals(3L, result.checkpoint());
        assertEquals(123L, wallet("M1").balance());
        assertEquals(0, rig.projection.heldNow());
    }

    @Test
    void deliverDoesNotMoveTheCheckpoint() {
        StoredEvent e1 = rig.events.putEarned("M1", 100, "A");

        rig.projection.deliver(e1);

        assertEquals(0L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        // the poller later passes the same event and ignores it
        StepResult result = rig.projection.step(10);
        assertEquals(0L, result.applied());
        assertEquals(1L, result.duplicatesIgnored());
        assertEquals(1L, result.checkpoint());
    }

    @Test
    void legacyEventsAreUpcastWhileProjecting() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putLegacyEarned("M1", 50);
        rig.events.putLegacyRedeemed("M1", 20);

        rig.projection.step(10);

        List<HistoryEntry> history = rig.readModel.history("M1");
        assertEquals(3, history.size());
        assertEquals("A", history.get(0).reason());
        assertEquals("LEGACY", history.get(1).reason());
        assertEquals(50L, history.get(1).points());
        assertEquals("LEGACY", history.get(2).reason());
        assertEquals("PointsRedeemed", history.get(2).type());
        assertEquals(20L, history.get(2).points());
        assertEquals(130L, history.get(2).balanceAfter());
        assertEquals(130L, wallet("M1").balance());
    }

    @Test
    void rebuildClearsTheReadModelAndReplaysEverythingInBatches() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putEarned("M2", 10, "B");
        rig.events.putRedeemed("M1", 30, "C");
        rig.events.putEarned("M2", 5, "D");
        rig.events.putEarned("M3", 1, "E");
        rig.projection.step(2);
        rig.readModel.corrupt("M1", 999);

        RebuildResult result = rig.projection.rebuild();

        assertEquals(5L, result.replayed());
        assertEquals(3, result.members());
        assertEquals(5L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(70L, wallet("M1").balance());
        assertEquals(15L, wallet("M2").balance());
        assertEquals(1L, wallet("M3").balance());
        assertEquals(2, rig.readModel.history("M1").size());
        assertEquals(1L, rig.projection.status("auto", false).rebuilds());
    }

    @Test
    void rebuildOfAnEmptyStoreIsHarmless() {
        RebuildResult result = rig.projection.rebuild();

        assertEquals(0L, result.replayed());
        assertEquals(0, result.members());
        assertEquals(0L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(1L, rig.projection.status("auto", false).rebuilds());
    }

    @Test
    void rebuildDropsHeldEventsBecauseTheyAreReadAgainFromTheStore() {
        rig.events.putEarned("M1", 100, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 20, "B");
        rig.projection.deliver(e2);
        assertEquals(1, rig.projection.heldNow());

        rig.projection.rebuild();

        assertEquals(0, rig.projection.heldNow());
        assertEquals(120L, wallet("M1").balance());
        assertEquals(2, rig.readModel.history("M1").size());
    }

    @Test
    void aNewProjectorResumesFromTheStoredCheckpointWithoutReapplying() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putEarned("M1", 20, "B");
        rig.projection.step(10);
        rig.events.putEarned("M1", 3, "C");

        ProjectionService restarted = new ProjectionService(rig.events, rig.readModel, rig.checkpoints,
                rig.serde, ProjectionRig.REBUILD_BATCH);
        StepResult result = restarted.step(10);

        assertEquals(1L, result.applied());
        assertEquals(0L, result.duplicatesIgnored());
        assertEquals(3L, result.checkpoint());
        assertEquals(123L, wallet("M1").balance());
    }

    @Test
    void statusReportsLagAndPassesModeAndPausedThrough() {
        rig.events.putEarned("M1", 1, "A");
        rig.events.putEarned("M1", 1, "B");
        rig.events.putEarned("M1", 1, "C");

        ProjectionStatus before = rig.projection.status("manual", true);
        assertEquals("manual", before.mode());
        assertTrue(before.paused());
        assertEquals(0L, before.checkpoint());
        assertEquals(3L, before.headPosition());
        assertEquals(3L, before.lagEvents());

        rig.projection.step(2);
        ProjectionStatus after = rig.projection.status("auto", false);
        assertEquals("auto", after.mode());
        assertEquals(2L, after.checkpoint());
        assertEquals(1L, after.lagEvents());
        assertEquals(2L, after.applied());
    }

    @Test
    void lagIsNeverNegative() {
        rig.events.putEarned("M1", 1, "A");
        rig.projection.step(10);
        // simulate a store that was reset behind the projector's back
        rig.events.reset();

        ProjectionStatus status = rig.projection.status("auto", false);

        assertEquals(0L, status.headPosition());
        assertEquals(1L, status.checkpoint());
        assertEquals(0L, status.lagEvents());
    }

    @Test
    void resetForgetsHeldEventsAndCounters() {
        rig.events.putEarned("M1", 1, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 1, "B");
        rig.projection.deliver(e2);
        rig.projection.step(10);
        rig.projection.rebuild();

        rig.projection.reset();

        ProjectionStatus status = rig.projection.status("auto", false);
        assertEquals(0L, status.applied());
        assertEquals(0L, status.duplicatesIgnored());
        assertEquals(0L, status.outOfOrderHeld());
        assertEquals(0, status.heldNow());
        assertEquals(0L, status.rebuilds());
    }

    @Test
    void resetAllClearsTheStoresAndTheProjectorStateAndTheNewWorldProjectsFromPositionOne() {
        rig.events.putEarned("M1", 100, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 20, "B");
        StoredEvent e3 = rig.events.putEarned("M1", 3, "C");
        rig.projection.step(1);
        rig.projection.deliver(e3);
        rig.projection.deliver(e2);
        rig.projection.rebuild();
        rig.projection.deliver(e3);

        rig.projection.resetAll(() -> {
            rig.events.reset();
            rig.readModel.reset();
            rig.checkpoints.reset();
        });

        ProjectionStatus status = rig.projection.status("auto", false);
        assertEquals(0L, status.checkpoint());
        assertEquals(0L, status.headPosition());
        assertEquals(0L, status.applied());
        assertEquals(0L, status.duplicatesIgnored());
        assertEquals(0L, status.outOfOrderHeld());
        assertEquals(0, status.heldNow());
        assertEquals(0L, status.rebuilds());
        assertTrue(rig.readModel.wallet("M1").isEmpty());

        // positions restart at 1 in the new world and the projector (checkpoint 0) reads them from the start
        rig.events.putEarned("M1", 7, "D");
        StepResult result = rig.projection.step(10);
        assertEquals(1L, result.applied());
        assertEquals(1L, result.checkpoint());
        assertEquals(7L, wallet("M1").balance());
    }

    @Test
    @Timeout(20)
    void resetAllHoldsTheProjectorLockWhileTheStoresAreCleared() throws Exception {
        rig.events.putEarned("M1", 100, "A");
        ExecutorService pool = Executors.newSingleThreadExecutor();
        AtomicReference<Future<StepResult>> otherPass = new AtomicReference<>();
        try {
            rig.projection.resetAll(() -> {
                rig.events.reset();
                rig.readModel.reset();
                rig.checkpoints.reset();
                // A pass started by another thread while the reset runs must wait for the lock (a negative,
                // bounded check: it can only fail to detect a missing lock, never fail with a correct one).
                Callable<StepResult> task = () -> rig.projection.step(10);
                Future<StepResult> pass = pool.submit(task);
                otherPass.set(pass);
                assertThrows(TimeoutException.class, () -> pass.get(100, TimeUnit.MILLISECONDS));
            });
            // The queued pass now runs against the empty world and finds nothing.
            StepResult result = otherPass.get().get(10, TimeUnit.SECONDS);
            assertEquals(0L, result.applied());
            assertEquals(0L, result.headPosition());
        } finally {
            pool.shutdownNow();
        }
        assertEquals(0L, rig.projection.status("auto", false).applied());
        assertTrue(rig.readModel.wallet("M1").isEmpty());
    }

    @Test
    void aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRaw("M1", 2, 2, "NoSuchEvent", "{\"points\":1,\"reason\":\"X\"}", "c-bad");
        rig.events.putEarned("M2", 5, "B");

        assertThrows(RuntimeException.class, () -> rig.projection.step(10));

        assertEquals(1L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(100L, wallet("M1").balance());
        assertEquals(1, wallet("M1").lastVersion());
        assertTrue(rig.readModel.wallet("M2").isEmpty());
    }

    @Test
    void invalidArgumentsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> rig.projection.step(0));
        assertThrows(IllegalArgumentException.class, () -> new ProjectionService(rig.events, rig.readModel,
                rig.checkpoints, rig.serde, 0));
    }

    @Test
    @Timeout(20)
    void concurrentStepsNeverInterleaveBecauseOfTheSingleLock() throws Exception {
        for (int i = 0; i < 12; i++) {
            rig.events.putEarned("M1", 10, "R" + i);
        }
        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int round = 0; round < 10; round++) {
                        rig.projection.step(3);
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        // If two passes had interleaved, the read model would have refused a second row (StoreException)
        // or applied an event twice: both would have surfaced as an exception above or a wrong balance here.
        assertEquals(120L, wallet("M1").balance());
        assertEquals(12, wallet("M1").lastVersion());
        assertEquals(12, rig.readModel.history("M1").size());
        assertEquals(12L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(12L, rig.projection.status("auto", false).applied());
    }
}
