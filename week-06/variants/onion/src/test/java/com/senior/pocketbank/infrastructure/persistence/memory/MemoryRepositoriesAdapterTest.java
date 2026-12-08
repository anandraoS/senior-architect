package com.senior.pocketbank.infrastructure.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;

/**
 * Adapter test of the memory repositories: ordering guarantees (accounts by id, ascending lock order whatever the argument
 * order, ledger oldest first), the sequence, the idempotency lookup and the duplicate-key contract.
 */
class MemoryRepositoriesAdapterTest {

    private MemoryWorld world;

    @BeforeEach
    void setUp() {
        world = new MemoryWorld();
    }

    private static Transfer transfer(String id, String key) {
        return new Transfer(id, key, "hash", "ACC-A", "ACC-B", 100, 99_900, 100_100, "2026-01-02T03:04:05Z");
    }

    @Test
    void findAllReturnsTheFixtureOrderedById() {
        List<Account> all = world.accounts.findAll();
        assertEquals(List.of("ACC-A", "ACC-B"), all.stream().map(Account::id).toList());
        world.accounts.save(new Account("ACC-0", "Zero Holder", 1, 1));
        assertEquals(List.of("ACC-0", "ACC-A", "ACC-B"), world.accounts.findAll().stream().map(Account::id).toList());
    }

    @Test
    void lockForTransferReturnsAscendingIdOrderWhateverTheArgumentOrder() {
        assertEquals(List.of("ACC-A", "ACC-B"),
                world.accounts.lockForTransfer("ACC-A", "ACC-B").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A", "ACC-B"),
                world.accounts.lockForTransfer("ACC-B", "ACC-A").stream().map(Account::id).toList());
    }

    @Test
    void lockForTransferOmitsAccountsThatDoNotExist() {
        assertEquals(List.of("ACC-B"), world.accounts.lockForTransfer("ACC-Z", "ACC-B").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A"), world.accounts.lockForTransfer("ACC-A", "bad_id").stream().map(Account::id).toList());
        assertTrue(world.accounts.lockForTransfer("ACC-Y", "ACC-Z").isEmpty());
    }

    @Test
    void transferIdsFollowTheSequenceFromOne() {
        assertEquals("TRF-000001", world.transfers.nextTransferId());
        assertEquals("TRF-000002", world.transfers.nextTransferId());
        assertEquals("TRF-000003", world.transfers.nextTransferId());
    }

    @Test
    void aStoredTransferIsFoundByIdAndByKey() {
        Transfer stored = transfer("TRF-000001", "key-0000001");
        world.transfers.save(stored);
        assertEquals(stored, world.transfers.findById("TRF-000001").orElseThrow());
        assertEquals(stored, world.transfers.findByIdempotencyKey("key-0000001").orElseThrow());
        assertTrue(world.transfers.findById("TRF-000002").isEmpty());
        assertTrue(world.transfers.findByIdempotencyKey("other-key-01").isEmpty());
        assertEquals(1, world.transfers.count());
    }

    @Test
    void aDuplicateIdempotencyKeyIsRefusedAndStoresNothing() {
        world.transfers.save(transfer("TRF-000001", "key-0000001"));
        assertThrows(DuplicateIdempotencyKeyException.class,
                () -> world.transfers.save(transfer("TRF-000002", "key-0000001")));
        assertEquals(1, world.transfers.count());
        assertTrue(world.transfers.findById("TRF-000002").isEmpty());
    }

    @Test
    void ledgerLinesComeBackOldestFirstPerAccount() {
        world.ledger.append(new LedgerEntry("TRF-000001", "ACC-A", LedgerEntry.Direction.DEBIT, 100, 99_900));
        world.ledger.append(new LedgerEntry("TRF-000001", "ACC-B", LedgerEntry.Direction.CREDIT, 100, 100_100));
        world.ledger.append(new LedgerEntry("TRF-000002", "ACC-A", LedgerEntry.Direction.CREDIT, 50, 99_950));
        List<LedgerEntry> forA = world.ledger.findByAccount("ACC-A");
        assertEquals(List.of("TRF-000001", "TRF-000002"), forA.stream().map(LedgerEntry::transferId).toList());
        assertEquals(1, world.ledger.findByAccount("ACC-B").size());
        assertEquals(3, world.ledger.count());
        assertTrue(world.ledger.findByAccount("ACC-Z").isEmpty());
    }

    @Test
    void transfersAcrossTheRealServiceWriteLedgerLinesInApplicationOrder() {
        world.transferService.transfer(new com.senior.pocketbank.application.TransferCommand("memory-key-0001", "ACC-B",
                "ACC-A", 700));
        List<LedgerEntry> all = world.ledger.findByAccount("ACC-B");
        assertEquals(LedgerEntry.Direction.DEBIT, all.get(0).direction(), "the sender's DEBIT line is written first");
        assertEquals(99_300, all.get(0).balanceAfterMinor());
        assertEquals(LedgerEntry.Direction.CREDIT, world.ledger.findByAccount("ACC-A").get(0).direction());
    }
}
