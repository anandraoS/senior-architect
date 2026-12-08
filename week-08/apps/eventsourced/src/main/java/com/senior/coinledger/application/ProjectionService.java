package com.senior.coinledger.application;

import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Projection (CQRS read side builder): turns the stored events into the read model (wallet rows and
 * history rows) and remembers how far it got in a checkpoint.
 *
 * <p>Principles shown here:
 * <ul>
 *   <li>PULL: the projector asks the event store for "everything after my checkpoint"; nothing is pushed.</li>
 *   <li>At-least-once, any order: {@link #deliver} is idempotent per (member, version). A version that was
 *       already applied is ignored; a version that skips ahead is held until its predecessors arrive.
 *       The primary key of the read model is the last line of defence and refuses a second row.</li>
 *   <li>The projector never reads the event store beyond the event it was given: the balance after an event
 *       is the previous projected balance plus or minus the event's points.</li>
 *   <li>ONE lock serialises step, deliver, rebuild, status and reset, so the worker thread, the lab
 *       endpoints and the tests never interleave.</li>
 * </ul>
 *
 * <p>A plain class: wired in the composition root, no Spring annotation.
 */
public final class ProjectionService {

    /** Name under which the projector stores its checkpoint. */
    public static final String PROJECTOR_NAME = "wallet-projection";

    private final EventStore events;
    private final ReadModelStore readModel;
    private final CheckpointStore checkpoints;
    private final EventSerde serde;
    private final int rebuildBatch;

    private final ReentrantLock lock = new ReentrantLock();

    // Everything below is guarded by 'lock'.
    private final Map<String, TreeMap<Integer, StoredEvent>> held = new HashMap<>();
    private long applied;
    private long duplicatesIgnored;
    private long outOfOrderHeld;
    private long rebuilds;

    /**
     * @param events       event store (read side of it only)
     * @param readModel    read model store
     * @param checkpoints  checkpoint store
     * @param serde        event serde (upcasts old schema versions on read)
     * @param rebuildBatch batch size of the replay in {@link #rebuild()}, at least 1
     */
    public ProjectionService(EventStore events, ReadModelStore readModel, CheckpointStore checkpoints,
                             EventSerde serde, int rebuildBatch) {
        if (rebuildBatch < 1) {
            throw new IllegalArgumentException("rebuildBatch must be at least 1");
        }
        this.events = events;
        this.readModel = readModel;
        this.checkpoints = checkpoints;
        this.serde = serde;
        this.rebuildBatch = rebuildBatch;
    }

    /**
     * One projector pass: reads at most {@code max} events after the checkpoint, delivers them in order and
     * moves the checkpoint to the position of the last event delivered. If a delivery fails, the checkpoint
     * still covers the events delivered before it (and a re-delivery would only be ignored as a duplicate).
     *
     * @param max at least 1
     * @return the counts of this pass only
     */
    public StepResult step(int max) {
        if (max < 1) {
            throw new IllegalArgumentException("max must be at least 1");
        }
        lock.lock();
        try {
            long start = checkpoints.get(PROJECTOR_NAME);
            long appliedBefore = applied;
            long heldBefore = outOfOrderHeld;
            long duplicatesBefore = duplicatesIgnored;
            long last = start;
            try {
                for (StoredEvent event : events.readAfter(start, max)) {
                    deliverLocked(event);
                    last = event.position();
                }
            } finally {
                if (last != start) {
                    checkpoints.set(PROJECTOR_NAME, last);
                }
            }
            return new StepResult(applied - appliedBefore, outOfOrderHeld - heldBefore,
                    duplicatesIgnored - duplicatesBefore, last, events.headPosition());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Delivers ONE event directly, ignoring the checkpoint order (used by the lab to inject a duplicate or
     * an event that skips ahead). Does not move the checkpoint.
     */
    public DeliveryOutcome deliver(StoredEvent event) {
        lock.lock();
        try {
            return deliverLocked(event);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Full rebuild: clears the read model, the checkpoint and the held events, then replays the whole event
     * store in position order in batches. Counts as one rebuild. The projector lock is held for the whole
     * replay, so a rebuild pauses projection.
     */
    public RebuildResult rebuild() {
        lock.lock();
        try {
            readModel.clear();
            checkpoints.set(PROJECTOR_NAME, 0L);
            held.clear();
            long replayed = 0;
            Set<String> members = new HashSet<>();
            long cursor = 0;
            try {
                while (true) {
                    List<StoredEvent> batch = events.readAfter(cursor, rebuildBatch);
                    if (batch.isEmpty()) {
                        break;
                    }
                    for (StoredEvent event : batch) {
                        deliverLocked(event);
                        cursor = event.position();
                        replayed++;
                        members.add(event.memberId());
                    }
                }
            } finally {
                if (cursor != 0L) {
                    checkpoints.set(PROJECTOR_NAME, cursor);
                }
            }
            rebuilds++;
            return new RebuildResult(replayed, members.size());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Snapshot of checkpoint, head and counters.
     *
     * @param mode   "auto" or "manual" (configuration, passed in)
     * @param paused whether the worker is paused (worker state, passed in)
     */
    public ProjectionStatus status(String mode, boolean paused) {
        lock.lock();
        try {
            long checkpoint = checkpoints.get(PROJECTOR_NAME);
            long head = events.headPosition();
            return new ProjectionStatus(mode, paused, checkpoint, head, Math.max(0L, head - checkpoint),
                    applied, duplicatesIgnored, outOfOrderHeld, heldCount(), rebuilds);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Forgets the held events and zeroes the counters; the stores themselves are reset by the caller. The lab
     * reset should use {@link #resetAll(Runnable)} instead, which also holds the lock while the stores are cleared.
     */
    public void reset() {
        lock.lock();
        try {
            held.clear();
            applied = 0;
            duplicatesIgnored = 0;
            outOfOrderHeld = 0;
            rebuilds = 0;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Lab reset of the whole world under the projector lock: runs {@code storeResets} (which clears the event
     * store, the snapshots, the read model and the checkpoint) and then forgets the held events and zeroes the
     * counters, all while holding the one projector lock.
     *
     * <p>Why: a projector pass that was already past the worker's pause check would otherwise be able to read
     * the old events, write the old read model or, worst, set the checkpoint to an old position AFTER the
     * stores were cleared; with the position counter restarting at 1 the projector would then skip the first
     * events of the new world. Under the lock a pass either finished before the reset or starts after it and
     * sees empty stores and checkpoint 0. The lock order (projector lock, then a store's own lock) is the
     * same as in {@link #step}, and no store ever takes the projector lock, so this cannot deadlock.
     *
     * @param storeResets the resets of the stores, run exactly once with the lock held; must not call back into
     *                    this service from another thread and wait for it
     */
    public void resetAll(Runnable storeResets) {
        lock.lock();
        try {
            storeResets.run();
            held.clear();
            applied = 0;
            duplicatesIgnored = 0;
            outOfOrderHeld = 0;
            rebuilds = 0;
        } finally {
            lock.unlock();
        }
    }

    /** Number of events currently on hold. */
    public int heldNow() {
        lock.lock();
        try {
            return heldCount();
        } finally {
            lock.unlock();
        }
    }

    // ---- everything below runs with the lock held ----

    private int heldCount() {
        int total = 0;
        for (TreeMap<Integer, StoredEvent> perMember : held.values()) {
            total += perMember.size();
        }
        return total;
    }

    private DeliveryOutcome deliverLocked(StoredEvent event) {
        String member = event.memberId();
        int lastVersion = readModel.lastVersion(member);
        if (event.version() <= lastVersion) {
            duplicatesIgnored++;
            return DeliveryOutcome.DUPLICATE_IGNORED;
        }
        if (event.version() == lastVersion + 1) {
            applyLocked(event);
            drainHeld(member);
            return DeliveryOutcome.APPLIED;
        }
        TreeMap<Integer, StoredEvent> perMember = held.computeIfAbsent(member, k -> new TreeMap<>());
        if (perMember.containsKey(event.version())) {
            duplicatesIgnored++;
            return DeliveryOutcome.DUPLICATE_IGNORED;
        }
        perMember.put(event.version(), event);
        outOfOrderHeld++;
        return DeliveryOutcome.HELD_OUT_OF_ORDER;
    }

    /** Writes the next event of a member to the read model (history row, wallet balance, last version). */
    private void applyLocked(StoredEvent event) {
        WalletEvent domainEvent = serde.toDomain(event);
        long previous = readModel.wallet(event.memberId()).map(WalletView::balance).orElse(0L);
        long points = pointsOf(domainEvent);
        String reason = reasonOf(domainEvent);
        long balanceAfter = switch (domainEvent) {
            case PointsEarned earned -> previous + earned.points();
            case PointsRedeemed redeemed -> previous - redeemed.points();
        };
        readModel.append(event.memberId(), new HistoryEntry(event.version(), event.eventId(), event.type(),
                points, reason, event.recordedAt(), balanceAfter));
        applied++;
    }

    /** Applies the held events of a member that have become the next version, and drops stale ones. */
    private void drainHeld(String member) {
        TreeMap<Integer, StoredEvent> perMember = held.get(member);
        if (perMember == null) {
            return;
        }
        while (true) {
            int lastVersion = readModel.lastVersion(member);
            // A held event whose version has been applied meanwhile (for example by the poller) is stale.
            perMember.headMap(lastVersion, true).clear();
            StoredEvent next = perMember.get(lastVersion + 1);
            if (next == null) {
                break;
            }
            applyLocked(next);
            perMember.remove(lastVersion + 1);
        }
        if (perMember.isEmpty()) {
            held.remove(member);
        }
    }

    private static long pointsOf(WalletEvent event) {
        return switch (event) {
            case PointsEarned earned -> earned.points();
            case PointsRedeemed redeemed -> redeemed.points();
        };
    }

    private static String reasonOf(WalletEvent event) {
        return switch (event) {
            case PointsEarned earned -> earned.reason();
            case PointsRedeemed redeemed -> redeemed.reason();
        };
    }
}
