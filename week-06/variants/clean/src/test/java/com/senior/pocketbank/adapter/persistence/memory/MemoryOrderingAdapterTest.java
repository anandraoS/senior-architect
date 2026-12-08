package com.senior.pocketbank.adapter.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.usecase.DuplicateIdempotencyKeyException;

/** Adapter test of the memory gateways (no Spring): the ordering promises the use-case ports make. */
class MemoryOrderingAdapterTest {

    private final MemoryWorld world = new MemoryWorld();

    private static TransferRecord transfer(String id, String key) {
        return new TransferRecord(id, key, "hash", "ACC-A", "ACC-B", 100L, 99_900L, 100_100L,
                Instant.parse("2026-01-01T00:00:00Z"));
    }

    private void addAccounts(String... ids) {
        for (String id : ids) {
            world.accounts.save(new Account(id, "Holder " + id, 10L, 10L));
        }
    }

    private static List<String> ids(List<Account> accounts) {
        return accounts.stream().map(Account::id).toList();
    }

    @Test
    void accountListIsAscendingByIdWhateverTheInsertionOrder() {
        addAccounts("ACC-C", "ACC-0", "ACC-AA");
        assertEquals(List.of("ACC-0", "ACC-A", "ACC-AA", "ACC-B", "ACC-C"), ids(world.accounts.findAll()));
    }

    @Test
    void lockForUpdateReturnsTheLowerIdFirstWhateverTheArgumentOrder() {
        assertEquals(List.of("ACC-A", "ACC-B"), ids(world.accounts.lockForUpdate("ACC-B", "ACC-A")));
        assertEquals(List.of("ACC-A", "ACC-B"), ids(world.accounts.lockForUpdate("ACC-A", "ACC-B")));
    }

    @Test
    void lockForUpdateSkipsAccountsThatDoNotExist() {
        assertEquals(List.of("ACC-B"), ids(world.accounts.lockForUpdate("ACC-Z", "ACC-B")));
        assertEquals(List.of("ACC-A"), ids(world.accounts.lockForUpdate("ACC-A", "ACC-Z")));
        assertTrue(world.accounts.lockForUpdate("ACC-Y", "ACC-Z").isEmpty());
    }

    @Test
    void findByIdAnswersEmptyForAnUnknownAccount() {
        assertEquals(Optional.empty(), world.accounts.findById("ACC-Z"));
        assertEquals("Asha Rao", world.accounts.findById("ACC-A").orElseThrow().holder());
    }

    @Test
    void ledgerLinesComeBackOldestFirstAndPerAccount() {
        world.ledger.append(LedgerEntry.debit("TRF-000001", "ACC-A", 100L, 99_900L));
        world.ledger.append(LedgerEntry.credit("TRF-000001", "ACC-B", 100L, 100_100L));
        world.ledger.append(LedgerEntry.credit("TRF-000002", "ACC-A", 50L, 99_950L));
        world.ledger.append(LedgerEntry.debit("TRF-000002", "ACC-B", 50L, 100_050L));
        List<LedgerEntry> forA = world.ledger.findByAccount("ACC-A");
        assertEquals(List.of("TRF-000001", "TRF-000002"), forA.stream().map(LedgerEntry::transferId).toList());
        assertEquals(List.of(99_900L, 99_950L), forA.stream().map(LedgerEntry::balanceAfterMinor).toList());
        assertEquals(2, world.ledger.findByAccount("ACC-B").size());
        assertEquals(4L, world.ledger.countEntries());
    }

    @Test
    void transferNumbersFollowTheSixDigitSequence() {
        assertEquals("TRF-000001", world.transfers.nextId());
        assertEquals("TRF-000002", world.transfers.nextId());
        assertEquals("TRF-000003", world.transfers.nextId());
    }

    @Test
    void transfersAreFoundByIdAndByKeyAndCounted() {
        TransferRecord record = transfer("TRF-000001", "key-0001-ok");
        world.transfers.insert(record);
        assertEquals(Optional.of(record), world.transfers.findById("TRF-000001"));
        assertEquals(Optional.of(record), world.transfers.findByIdempotencyKey("key-0001-ok"));
        assertEquals(1L, world.transfers.countTransfers());
        assertTrue(world.transfers.findById("TRF-000002").isEmpty());
    }

    @Test
    void insertingASecondTransferWithTheSameKeyIsReportedAsADuplicate() {
        world.transfers.insert(transfer("TRF-000001", "key-0001-ok"));
        assertThrows(DuplicateIdempotencyKeyException.class,
                () -> world.transfers.insert(transfer("TRF-000002", "key-0001-ok")));
        assertEquals(1L, world.transfers.countTransfers());
    }
}
