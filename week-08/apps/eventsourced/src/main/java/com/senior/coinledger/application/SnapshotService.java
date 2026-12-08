package com.senior.coinledger.application;

import java.util.concurrent.atomic.AtomicLong;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.domain.WalletState;

/**
 * Application service: decides when to snapshot and takes snapshots.
 *
 * <p>A snapshot is an optimisation, never a source of truth. Therefore {@link #maybeSnapshot(WalletState)}, which runs after
 * a command was already stored, swallows any failure and only counts it: a broken snapshot store must not turn a
 * successful, durable command into an error for the client.
 */
public final class SnapshotService {

    private final SnapshotStore store;
    private final WalletQueryService query;
    private final int snapshotEvery;
    private final AtomicLong failures = new AtomicLong();

    /**
     * Creates the service.
     *
     * @param store         the snapshot store port
     * @param query         the query service (a snapshot is taken from a FULL replay)
     * @param snapshotEvery a snapshot is saved when {@code version % snapshotEvery == 0}; 0 or less turns automatic snapshots off
     */
    public SnapshotService(SnapshotStore store, WalletQueryService query, int snapshotEvery) {
        this.store = store;
        this.query = query;
        this.snapshotEvery = snapshotEvery;
    }

    /**
     * Saves a snapshot when the version is a multiple of the interval. Never throws for a failure of the store.
     *
     * @param state the state right after an event was stored
     */
    public void maybeSnapshot(WalletState state) {
        if (snapshotEvery <= 0 || state.version() <= 0 || state.version() % snapshotEvery != 0) {
            return;
        }
        try {
            store.save(new Snapshot(state.memberId(), state.version(), state.balance()));
        } catch (RuntimeException e) {
            failures.incrementAndGet();
        }
    }

    /**
     * Takes a snapshot of a member now, from a full replay of the stream (so a corrupted older snapshot cannot be copied
     * forward). A failure here is NOT swallowed: the caller asked for the snapshot explicitly.
     *
     * @param memberId the member id
     * @return the snapshot that was saved
     * @throws MemberNotFoundException when the member has no events
     */
    public Snapshot take(String memberId) {
        WalletState state = query.fullReplay(memberId);
        if (state.version() == 0) {
            throw new MemberNotFoundException(memberId);
        }
        Snapshot snapshot = new Snapshot(memberId, state.version(), state.balance());
        store.save(snapshot);
        return snapshot;
    }

    /**
     * How many automatic snapshot saves failed since the last {@link #resetCounters()}.
     *
     * @return the failure count
     */
    public long failures() {
        return failures.get();
    }

    /**
     * The configured interval.
     *
     * @return the number of events between snapshots (0 for off)
     */
    public int snapshotEvery() {
        return snapshotEvery;
    }

    /** Clears the failure counter (lab reset). */
    public void resetCounters() {
        failures.set(0);
    }
}
