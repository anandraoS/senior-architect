package com.senior.pocketbank.infrastructure.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.pocketbank.application.TransferCommand;
import com.senior.pocketbank.application.TransferFailedException;
import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.FailurePoint;

/**
 * Adapter test of the memory persistence: the unit of work takes the global lock, snapshots ALL state and restores it on
 * any exception (the memory counterpart of a database rollback). No Spring context; the adapter is built by hand.
 */
class MemoryUnitOfWorkAdapterTest {

    private MemoryWorld world;

    @BeforeEach
    void setUp() {
        world = new MemoryWorld();
    }

    private long balance(String id) {
        return world.accounts.findById(id).orElseThrow().balanceMinor();
    }

    @Test
    void aSuccessfulUnitOfWorkKeepsItsWrites() {
        world.unitOfWork.inTransaction(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 5, 100_000));
            return null;
        });
        assertEquals(5, balance("ACC-A"));
    }

    @Test
    void anExceptionRestoresAccountsTransfersLedgerAndSequence() {
        IllegalStateException boom = new IllegalStateException("boom");
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> world.unitOfWork.inTransaction(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1, 100_000));
            String id = world.transfers.nextTransferId();
            world.ledger.append(new LedgerEntry(id, "ACC-A", LedgerEntry.Direction.DEBIT, 99_999, 1));
            throw boom;
        }));
        assertSame(boom, thrown, "the same exception is rethrown unchanged");
        assertEquals(100_000, balance("ACC-A"), "accounts restored");
        assertEquals(0, world.ledger.count(), "ledger restored");
        assertEquals(0, world.transfers.count(), "transfers restored");
        assertEquals("TRF-000001", world.transfers.nextTransferId(), "the sequence is part of the snapshot");
    }

    @Test
    void anErrorAlsoRestoresTheSnapshot() {
        assertThrows(AssertionError.class, () -> world.unitOfWork.inTransaction(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1, 100_000));
            throw new AssertionError("fatal");
        }));
        assertEquals(100_000, balance("ACC-A"));
    }

    @Test
    void theLockIsReleasedAfterAFailure() throws Exception {
        assertThrows(IllegalStateException.class, () -> world.unitOfWork.inTransaction(() -> {
            throw new IllegalStateException("boom");
        }));
        assertFalse(world.store.isLocked(), "the failed unit of work released the global lock");
        // another thread can enter at once
        CompletableFuture<Long> other = CompletableFuture.supplyAsync(
                () -> world.unitOfWork.inTransaction(() -> world.accounts.findById("ACC-B").orElseThrow().balanceMinor()));
        assertEquals(100_000L, other.get(10, TimeUnit.SECONDS));
    }

    @Test
    void nestedUnitsOfWorkAreRefusedAndLeaveTheStateConsistent() {
        assertThrows(IllegalStateException.class, () -> world.unitOfWork.inTransaction(
                () -> world.unitOfWork.inTransaction(() -> "inner")));
        assertFalse(world.store.isLocked());
        assertEquals(100_000, balance("ACC-A"));
        assertEquals("ok", world.unitOfWork.inTransaction(() -> "ok"), "the store is usable afterwards");
    }

    @Test
    void aReadOnlyUnitOfWorkHoldsTheLockAndReleasesIt() {
        assertTrue(world.unitOfWork.inReadOnlyTransaction(() -> world.store.isLocked()));
        assertFalse(world.store.isLocked());
        assertThrows(IllegalStateException.class, () -> world.unitOfWork.inReadOnlyTransaction(() -> {
            throw new IllegalStateException("boom");
        }));
        assertFalse(world.store.isLocked());
    }

    @Test
    void resetRestoresTheFixtureAndRestartsTheSequence() {
        world.unitOfWork.inTransaction(() -> {
            world.accounts.save(new Account("ACC-A", "Asha Rao", 1, 100_000));
            world.transfers.nextTransferId();
            world.transfers.nextTransferId();
            return null;
        });
        int accounts = world.unitOfWork.inTransaction(world.fixture::reset);
        assertEquals(2, accounts);
        assertEquals(100_000, balance("ACC-A"));
        assertEquals("TRF-000001", world.transfers.nextTransferId());
    }

    @Test
    @Timeout(30)
    void aRolledBackTransferThroughTheRealServiceLeavesNothingAndGivesTheNumberBack() {
        world.arm(FailurePoint.AFTER_CREDIT);
        assertThrows(TransferFailedException.class,
                () -> world.transferService.transfer(new TransferCommand("memory-key-0001", "ACC-A", "ACC-B", 10_000)));
        assertEquals(100_000, balance("ACC-A"));
        assertEquals(100_000, balance("ACC-B"));
        assertEquals(0, world.ledger.count());
        assertEquals(0, world.transfers.count());
        assertTrue(world.transfers.findByIdempotencyKey("memory-key-0001").isEmpty(), "no key was stored");

        world.arm(FailurePoint.NONE);
        String id = world.transferService.transfer(new TransferCommand("memory-key-0001", "ACC-A", "ACC-B", 10_000))
                .transfer().transferId();
        assertEquals("TRF-000001", id, "the memory sequence is rolled back with everything else");
        assertTrue(world.auditService.summary().balanced());
    }
}
