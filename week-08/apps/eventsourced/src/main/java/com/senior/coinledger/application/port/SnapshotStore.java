package com.senior.coinledger.application.port;

import java.util.Optional;

/**
 * Port: storage of snapshots (at most one per member). A snapshot is a cache of a fold, never a source of truth.
 * Every method may throw {@link StoreException}.
 */
public interface SnapshotStore {

    /**
     * Finds a member's snapshot.
     *
     * @param memberId the member id
     * @return the snapshot, or empty
     */
    Optional<Snapshot> find(String memberId);

    /**
     * Saves a snapshot, replacing the member's previous one.
     *
     * @param snapshot the snapshot
     */
    void save(Snapshot snapshot);

    /**
     * Deletes one member's snapshot.
     *
     * @param memberId the member id
     * @return the number of snapshots deleted (0 or 1)
     */
    int deleteOne(String memberId);

    /**
     * Deletes every snapshot.
     *
     * @return the number deleted
     */
    int deleteAll();

    /** Removes everything (lab reset). */
    void reset();
}
