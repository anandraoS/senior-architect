package com.senior.coinledger.adapter.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.Snapshot;

/** Plain test of the in-memory snapshot store and checkpoint store. */
class InMemoryStoresMiscPlainTest {

    @Test
    void snapshotSaveReplacesThePreviousSnapshotOfTheMember() {
        InMemorySnapshotStore snapshots = new InMemorySnapshotStore();
        assertTrue(snapshots.find("M1").isEmpty());
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.save(new Snapshot("M1", 10, 250));
        assertEquals(new Snapshot("M1", 10, 250), snapshots.find("M1").orElseThrow());
    }

    @Test
    void snapshotDeleteOneAndDeleteAllReturnHowManyWereRemoved() {
        InMemorySnapshotStore snapshots = new InMemorySnapshotStore();
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.save(new Snapshot("M2", 5, 40));
        snapshots.save(new Snapshot("M3", 5, 10));
        assertEquals(1, snapshots.deleteOne("M1"));
        assertEquals(0, snapshots.deleteOne("M1"));
        assertTrue(snapshots.find("M1").isEmpty());
        assertEquals(2, snapshots.deleteAll());
        assertEquals(0, snapshots.deleteAll());
        assertTrue(snapshots.find("M2").isEmpty());
    }

    @Test
    void snapshotResetEmptiesTheStore() {
        InMemorySnapshotStore snapshots = new InMemorySnapshotStore();
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.reset();
        assertTrue(snapshots.find("M1").isEmpty());
    }

    @Test
    void checkpointIsZeroWhenUnknownAndSetReplacesIt() {
        InMemoryCheckpointStore checkpoints = new InMemoryCheckpointStore();
        assertEquals(0L, checkpoints.get("wallet-projection"));
        checkpoints.set("wallet-projection", 7);
        assertEquals(7L, checkpoints.get("wallet-projection"));
        checkpoints.set("wallet-projection", 12);
        assertEquals(12L, checkpoints.get("wallet-projection"));
    }

    @Test
    void checkpointNamesAreIndependentAndResetClearsAll() {
        InMemoryCheckpointStore checkpoints = new InMemoryCheckpointStore();
        checkpoints.set("wallet-projection", 7);
        checkpoints.set("other-projection", 3);
        assertEquals(3L, checkpoints.get("other-projection"));
        assertEquals(7L, checkpoints.get("wallet-projection"));
        checkpoints.reset();
        assertEquals(0L, checkpoints.get("wallet-projection"));
        assertEquals(0L, checkpoints.get("other-projection"));
    }
}
