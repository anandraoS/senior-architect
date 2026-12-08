package com.senior.pocketbank.adapter.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.usecase.FailureKind;
import com.senior.pocketbank.usecase.FailurePoint;
import com.senior.pocketbank.usecase.RecordingTransferOutput;

/**
 * Adapter test of the memory persistence (no Spring): the snapshot rollback of {@link MemoryStore}, first through the unit of
 * work directly (what exactly is restored), then through the real transfer interactor with an injected failure.
 */
class MemoryRollbackAdapterTest {

    private final MemoryWorld world = new MemoryWorld();

    private static TransferRecord sampleTransfer(String id, String key) {
        return new TransferRecord(id, key, "hash", "ACC-A", "ACC-B", 100L, 99_900L, 100_100L,
                java.time.Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void failedUnitRestoresTheAccountsAndRethrowsTheSameException() {
        IllegalStateException boom = new IllegalStateException("boom");
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1L, 100_000L));
            throw boom;
        }));
        assertSame(boom, thrown);
        assertEquals(100_000L, world.balance("ACC-A"));
    }

    @Test
    void failedUnitRestoresTheTransferAndTheKeyIndex() {
        assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            world.transfers.insert(sampleTransfer("TRF-000001", "key-0001-ok"));
            throw new IllegalStateException("boom");
        }));
        assertTrue(world.transfers.findById("TRF-000001").isEmpty());
        assertTrue(world.transfers.findByIdempotencyKey("key-0001-ok").isEmpty());
        assertEquals(0L, world.transfers.countTransfers());
    }

    @Test
    void failedUnitRestoresTheLedger() {
        assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            world.ledger.append(LedgerEntry.debit("TRF-000001", "ACC-A", 100L, 99_900L));
            throw new IllegalStateException("boom");
        }));
        assertEquals(0L, world.ledger.countEntries());
        assertTrue(world.ledger.findByAccount("ACC-A").isEmpty());
    }

    @Test
    void failedUnitGivesTheSequenceNumberBack() {
        assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            assertEquals("TRF-000001", world.transfers.nextId());
            throw new IllegalStateException("boom");
        }));
        assertEquals("TRF-000001", world.transfers.nextId(), "the number of the rolled-back unit is issued again");
    }

    @Test
    void successfulUnitKeepsEverything() {
        String id = world.transactions.execute(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 99_900L, 100_000L));
            String next = world.transfers.nextId();
            world.transfers.insert(sampleTransfer(next, "key-0001-ok"));
            world.ledger.append(LedgerEntry.debit(next, "ACC-A", 100L, 99_900L));
            return next;
        });
        assertEquals("TRF-000001", id);
        assertEquals(99_900L, world.balance("ACC-A"));
        assertEquals(1L, world.transfers.countTransfers());
        assertEquals(1L, world.ledger.countEntries());
        assertEquals("TRF-000002", world.transfers.nextId());
    }

    @Test
    void errorsAreRolledBackToo() {
        assertThrows(AssertionError.class, () -> world.transactions.execute(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1L, 100_000L));
            throw new AssertionError("an Error, not an Exception");
        }));
        assertEquals(100_000L, world.balance("ACC-A"));
    }

    @Test
    void nestedUnitOfWorkIsRejectedAndTheOuterOneRollsBack() {
        assertThrows(IllegalStateException.class, () -> world.transactions.execute(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1L, 100_000L));
            return world.transactions.execute(() -> "inner");
        }));
        assertEquals(100_000L, world.balance("ACC-A"));
        assertFalse(world.store.isLockHeld(), "the lock is released after the failure");
    }

    @Test
    void resetRestoresTheFixtureAfterRealTransfers() {
        world.transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        world.transfers.nextId();
        world.fixtures.reset();
        assertEquals(100_000L, world.balance("ACC-A"));
        assertEquals(100_000L, world.balance("ACC-B"));
        assertEquals(0L, world.transfers.countTransfers());
        assertEquals(0L, world.ledger.countEntries());
        assertEquals("TRF-000001", world.transfers.nextId(), "the sequence restarts at 1");
        assertTrue(world.transfers.findByIdempotencyKey("key-0001-ok").isEmpty(), "stored keys are deleted");
    }

    @Test
    void injectedFailureAfterDebitLeavesNothingBehind() {
        assertRolledBackAt(FailurePoint.AFTER_DEBIT);
    }

    @Test
    void injectedFailureAfterCreditLeavesNothingBehindNotEvenTheLedger() {
        assertRolledBackAt(FailurePoint.AFTER_CREDIT);
    }

    private void assertRolledBackAt(FailurePoint point) {
        world.faults.arm(point);
        RecordingTransferOutput failed = world.transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(List.of("failure"), failed.calls());
        assertEquals(FailureKind.TRANSFER_FAILED, failed.failureKind());
        assertEquals(100_000L, world.balance("ACC-A"), point + ": source balance");
        assertEquals(100_000L, world.balance("ACC-B"), point + ": destination balance");
        assertEquals(0L, world.transfers.countTransfers(), point + ": transfers");
        assertEquals(0L, world.ledger.countEntries(), point + ": ledger");
        assertTrue(world.transfers.findByIdempotencyKey("key-0001-ok").isEmpty(), point + ": key");

        world.faults.arm(FailurePoint.NONE);
        RecordingTransferOutput retry = world.transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(List.of("success"), retry.calls(), "the same key succeeds after the rollback");
        assertEquals("TRF-000001", retry.response().transferId(), point + ": the sequence is part of the snapshot");
        assertTrue(world.audit.execute().balanced());
    }
}
