package com.senior.coinledger.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.WalletEvent;
import com.senior.coinledger.domain.WalletState;

/**
 * Application service on the WRITE side's read path: rebuilds the aggregate state of a member from the event store.
 *
 * <p>These answers are strongly consistent because they come from the event log itself (never from the read model).
 * A snapshot only shortens the replay: it is used when it is plausible (its version is not above the head of the stream)
 * and the events after it are folded on top. A missing or implausible snapshot is ignored and the whole stream is
 * replayed, so a snapshot can never make an answer wrong by being absent and can only do so by being wrong in its
 * balance, which reconciliation detects.
 */
public final class WalletQueryService {

    private final EventStore events;
    private final SnapshotStore snapshots;
    private final EventSerde serde;

    /**
     * Creates the service.
     *
     * @param events    the event store port
     * @param snapshots the snapshot store port
     * @param serde     the event serde (upcasting on read)
     */
    public WalletQueryService(EventStore events, SnapshotStore snapshots, EventSerde serde) {
        this.events = events;
        this.snapshots = snapshots;
        this.serde = serde;
    }

    /**
     * The current state of a member: a usable snapshot plus the tail events, or a full replay.
     *
     * @param memberId the member id
     * @return the state; version 0 and balance 0 for a member without events
     */
    public WalletState currentState(String memberId) {
        int head = events.currentVersion(memberId);
        if (head == 0) {
            return WalletState.empty(memberId);
        }
        WalletState start = usableSnapshot(memberId, head);
        return replayFrom(memberId, start, Integer.MAX_VALUE);
    }

    /**
     * The state of a member as of a version (time travel): the fold of the first {@code version} events. A snapshot is used
     * only when its version is not above the requested version (and not above the head).
     *
     * <p>A version above the head is not an error here: the result then has the head version, and the caller compares
     * {@code state.version()} with the requested one to answer "version not found".
     *
     * @param memberId the member id
     * @param version  the version (0 gives the empty state)
     * @return the state at {@code min(version, head)}
     * @throws IllegalArgumentException for a negative version
     */
    public WalletState stateAsOf(String memberId, int version) {
        if (version < 0) {
            throw new IllegalArgumentException("version must not be negative");
        }
        if (version == 0) {
            return WalletState.empty(memberId);
        }
        int head = events.currentVersion(memberId);
        if (head == 0) {
            return WalletState.empty(memberId);
        }
        WalletState start = usableSnapshot(memberId, Math.min(head, version));
        return replayFrom(memberId, start, version);
    }

    /**
     * The state from a FULL replay of the stream, never through a snapshot (used to take a trustworthy snapshot and by
     * reconciliation-style checks).
     *
     * @param memberId the member id
     * @return the state
     */
    public WalletState fullReplay(String memberId) {
        return replayFrom(memberId, WalletState.empty(memberId), Integer.MAX_VALUE);
    }

    /**
     * Tests whether a member has at least one event.
     *
     * @param memberId the member id
     * @return true when the stream is not empty
     */
    public boolean exists(String memberId) {
        return events.currentVersion(memberId) > 0;
    }

    /** The snapshot as a starting state when its version is between 1 and {@code limit}; the empty state otherwise. */
    private WalletState usableSnapshot(String memberId, int limit) {
        Optional<Snapshot> found;
        try {
            found = snapshots.find(memberId);
        } catch (StoreException e) {
            // A snapshot is an optimisation: when it cannot be read, replay the stream instead of failing the request.
            return WalletState.empty(memberId);
        }
        if (found.isPresent()) {
            Snapshot snapshot = found.get();
            if (snapshot.version() >= 1 && snapshot.version() <= limit) {
                return new WalletState(memberId, snapshot.balance(), snapshot.version());
            }
        }
        return WalletState.empty(memberId);
    }

    /** Loads the events after the start state, keeps those up to {@code lastVersion}, upcasts and folds them. */
    private WalletState replayFrom(String memberId, WalletState start, int lastVersion) {
        List<StoredEvent> stored = events.loadStream(memberId, start.version());
        List<WalletEvent> decoded = new ArrayList<>(stored.size());
        int expected = start.version();
        for (StoredEvent event : stored) {
            if (event.version() > lastVersion) {
                break;
            }
            expected++;
            if (event.version() != expected) {
                throw new StoreException("the event stream of a member is not contiguous");
            }
            decoded.add(serde.toDomain(event));
        }
        return WalletState.rehydrate(memberId, start, decoded);
    }
}
