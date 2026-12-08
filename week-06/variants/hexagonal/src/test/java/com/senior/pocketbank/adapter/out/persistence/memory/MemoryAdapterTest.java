package com.senior.pocketbank.adapter.out.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;
import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Command;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.service.AuditService;
import com.senior.pocketbank.application.service.QueryAccountsService;
import com.senior.pocketbank.application.service.QueryTransferService;
import com.senior.pocketbank.application.service.TransferMoneyService;
import com.senior.pocketbank.bootstrap.MemoryTransactionExecutor;
import com.senior.pocketbank.bootstrap.TransactionalAuditUseCase;
import com.senior.pocketbank.bootstrap.TransactionalTransferUseCase;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Adapter test of the MEMORY persistence adapters wired exactly as the composition root wires them: the shared
 * {@link MemoryStore}, the {@code MemoryTransactionExecutor}, the real application services and the two decorators. No
 * Spring, no database, no secret. It covers the snapshot rollback (including the id sequence), the ordering contracts
 * (accounts by id, pair in ascending id order, ledger oldest first), the refusal of writes outside a unit of work, and the
 * concurrency contract (no lost money, no deadlock, one transfer per key). GENERATED / NOT EXECUTED.
 */
class MemoryAdapterTest {

    private MemoryStore store;
    private LabFaultAdapter faults;
    private MemoryAccountAdapter accountAdapter;
    private MemoryTransferStoreAdapter transferAdapter;
    private MemoryLedgerAdapter ledgerAdapter;
    private MemoryTransactionExecutor executor;
    private MemoryFixtureAdapter fixture;
    private TransferMoneyUseCase transfers;
    private QueryAccountsUseCase accounts;
    private QueryTransferUseCase queryTransfer;
    private AuditUseCase audit;

    @BeforeEach
    void setUp() {
        store = new MemoryStore();
        faults = new LabFaultAdapter();
        accountAdapter = new MemoryAccountAdapter(store);
        transferAdapter = new MemoryTransferStoreAdapter(store);
        ledgerAdapter = new MemoryLedgerAdapter(store);
        fixture = new MemoryFixtureAdapter(store);
        executor = new MemoryTransactionExecutor(store);
        transfers = new TransactionalTransferUseCase(new TransferMoneyService(accountAdapter, accountAdapter,
                transferAdapter, ledgerAdapter, faults, Clock.systemUTC()), executor);
        accounts = new QueryAccountsService(accountAdapter, ledgerAdapter);
        queryTransfer = new QueryTransferService(transferAdapter);
        audit = new TransactionalAuditUseCase(new AuditService(accountAdapter, transferAdapter, ledgerAdapter), executor);
    }

    private TransferMoneyUseCase.Result move(String key, String from, String to, long amount) {
        return transfers.transfer(new Command(key, from, to, amount));
    }

    private long balance(String id) {
        return accounts.getAccount(id).balanceMinor();
    }

    private void assertUntouched(String context) {
        assertEquals(100_000L, balance("ACC-A"), context + ": ACC-A");
        assertEquals(100_000L, balance("ACC-B"), context + ": ACC-B");
        assertEquals(0L, transferAdapter.countTransfers(), context + ": transfers");
        assertEquals(0L, ledgerAdapter.countEntries(), context + ": ledger");
        assertTrue(audit.summary().balanced(), context + ": audit");
    }

    // ------------------------------------------------------------------------------------------ fixture and order

    @Test
    void theStoreStartsWithTheFixture() {
        assertEquals(2, accounts.listAccounts().size());
        assertUntouched("fresh store");
    }

    @Test
    void accountsAreListedInAscendingIdOrder() {
        List<QueryAccountsUseCase.AccountView> list = accounts.listAccounts();
        assertEquals("ACC-A", list.get(0).id());
        assertEquals("ACC-B", list.get(1).id());
    }

    @Test
    void thePairIsReturnedInAscendingIdOrderWhateverTheArgumentOrder() {
        Map<String, Account> forward = store.atomically(() -> accountAdapter.loadPairForUpdate("ACC-A", "ACC-B"));
        Map<String, Account> backward = store.atomically(() -> accountAdapter.loadPairForUpdate("ACC-B", "ACC-A"));
        assertEquals(List.of("ACC-A", "ACC-B"), new ArrayList<>(forward.keySet()));
        assertEquals(List.of("ACC-A", "ACC-B"), new ArrayList<>(backward.keySet()));
    }

    @Test
    void aMissingAccountIsLeftOutOfThePair() {
        Map<String, Account> pair = store.atomically(() -> accountAdapter.loadPairForUpdate("ACC-Z", "ACC-A"));
        assertEquals(List.of("ACC-A"), new ArrayList<>(pair.keySet()));
    }

    @Test
    void theLedgerIsReadOldestFirstAndPerAccount() {
        move("key-ledger-001", "ACC-A", "ACC-B", 10_000);
        move("key-ledger-002", "ACC-B", "ACC-A", 2_500);
        List<LedgerEntry> forA = ledgerAdapter.findByAccount("ACC-A");
        assertEquals(2, forA.size());
        assertEquals("TRF-000001", forA.get(0).transferId());
        assertEquals(LedgerEntry.Direction.DEBIT, forA.get(0).direction());
        assertEquals("TRF-000002", forA.get(1).transferId());
        assertEquals(LedgerEntry.Direction.CREDIT, forA.get(1).direction());
        assertEquals(4L, ledgerAdapter.countEntries());
    }

    // ---------------------------------------------------------------------------------------------- rollback

    @Test
    void aFailureAfterTheDebitRollsBackBalancesTransferLedgerAndKey() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> move("key-rollback-01", "ACC-A", "ACC-B", 10_000));
        assertUntouched("after AFTER_DEBIT");
        assertTrue(transferAdapter.findByIdempotencyKey("key-rollback-01").isEmpty(), "the key was rolled back too");
    }

    @Test
    void aFailureAfterTheCreditRollsBackEvenWithBothLedgerLinesWritten() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        assertThrows(InjectedFailureException.class, () -> move("key-rollback-02", "ACC-A", "ACC-B", 10_000));
        assertUntouched("after AFTER_CREDIT");
        assertTrue(transferAdapter.findTransfer("TRF-000001").isEmpty());
    }

    @Test
    void theSequenceIsPartOfTheSnapshotSoTheNextIdIsTheOneNeverUsed() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        assertThrows(InjectedFailureException.class, () -> move("key-sequence-01", "ACC-A", "ACC-B", 100));
        faults.arm(FailurePoint.NONE);
        TransferMoneyUseCase.Result result = move("key-sequence-01", "ACC-A", "ACC-B", 100);
        assertFalse(result.replayed(), "the failed attempt stored no key");
        assertEquals("TRF-000001", result.transfer().transferId());
    }

    @Test
    void aRetryWithTheSameKeyAfterTheFailureSucceeds() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> move("key-retry-0001", "ACC-A", "ACC-B", 10_000));
        faults.arm(FailurePoint.NONE);
        move("key-retry-0001", "ACC-A", "ACC-B", 10_000);
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(110_000L, balance("ACC-B"));
        assertTrue(audit.summary().balanced());
    }

    @Test
    void anyExceptionInsideAUnitOfWorkRestoresTheSnapshot() {
        assertThrows(IllegalArgumentException.class, () -> store.atomically(() -> {
            accountAdapter.saveAccount(new Account("ACC-A", "Asha Rao", 1L, 100_000L));
            ledgerAdapter.append(LedgerEntry.debit("TRF-000009", new Account("ACC-A", "Asha Rao", 1L, 100_000L), 99_999L));
            transferAdapter.nextTransferId();
            throw new IllegalArgumentException("any failure");
        }));
        assertUntouched("after a generic failure");
        String next = store.atomically(transferAdapter::nextTransferId);
        assertEquals("TRF-000001", next, "the sequence was restored too");
    }

    @Test
    void aSuccessfulUnitOfWorkIsKept() {
        store.atomically(() -> {
            accountAdapter.saveAccount(new Account("ACC-A", "Asha Rao", 5L, 100_000L));
            return Boolean.TRUE;
        });
        assertEquals(5L, balance("ACC-A"));
    }

    @Test
    void aValidationFailureStoresNothing() {
        assertThrows(DomainException.InsufficientFunds.class, () -> move("key-funds-00001", "ACC-A", "ACC-B", 100_001));
        assertThrows(DomainException.InvalidAmount.class, () -> move("key-amount-0001", "ACC-A", "ACC-B", 0));
        assertUntouched("after rejected requests");
        assertEquals("TRF-000001", move("key-funds-00001", "ACC-A", "ACC-B", 100).transfer().transferId());
    }

    // --------------------------------------------------------------------------------- unit-of-work discipline

    @Test
    void writesOutsideAUnitOfWorkAreRefused() {
        Account account = new Account("ACC-A", "Asha Rao", 1L, 100_000L);
        assertThrows(IllegalStateException.class, () -> accountAdapter.saveAccount(account));
        assertThrows(IllegalStateException.class, () -> ledgerAdapter.append(LedgerEntry.debit("TRF-000001", account, 1L)));
        assertThrows(IllegalStateException.class, () -> transferAdapter.nextTransferId());
        assertThrows(IllegalStateException.class, () -> accountAdapter.loadPairForUpdate("ACC-A", "ACC-B"));
        assertThrows(IllegalStateException.class, () -> fixture.resetToFixture());
        assertUntouched("after refused writes");
    }

    @Test
    void nestedUnitsOfWorkAreRefused() {
        assertThrows(IllegalStateException.class, () -> store.atomically(() -> store.atomically(() -> 1)));
        // the lock is released again: a new unit of work works
        assertEquals(7, (int) store.atomically(() -> 7));
    }

    @Test
    void theResetRestoresTheFixtureAndRestartsTheSequence() {
        move("key-reset-00001", "ACC-A", "ACC-B", 10_000);
        move("key-reset-00002", "ACC-A", "ACC-B", 10_000);
        executor.inTransaction(() -> {
            fixture.resetToFixture();
            return Boolean.TRUE;
        });
        assertUntouched("after reset");
        assertEquals("TRF-000001", move("key-reset-00001", "ACC-A", "ACC-B", 10_000).transfer().transferId());
    }

    @Test
    void aTransferCanBeReadBackWithItsStoredFields() {
        TransferMoneyUseCase.Result created = move("key-readback-01", "ACC-A", "ACC-B", 10_000);
        assertEquals(created.transfer(), queryTransfer.getTransfer("TRF-000001"));
        Transfer stored = transferAdapter.findByIdempotencyKey("key-readback-01").orElseThrow();
        assertEquals("TRF-000001", stored.id());
        assertEquals(64, stored.requestHash().length());
    }

    // ------------------------------------------------------------------------------------------ concurrency

    @Test
    @Timeout(60)
    void twentyParallelOppositeTransfersLoseNoMoneyAndNeverDeadlock() throws Exception {
        int tasks = 20;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<TransferMoneyUseCase.Result>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                boolean forward = i < tasks / 2;
                String key = String.format("par-%s-%02d", forward ? "ab" : "ba", i);
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return forward ? move(key, "ACC-A", "ACC-B", 1_000) : move(key, "ACC-B", "ACC-A", 1_000);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            go.countDown();
            for (Future<TransferMoneyUseCase.Result> future : futures) {
                assertFalse(future.get(30, TimeUnit.SECONDS).replayed());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100_000L, balance("ACC-A"));
        assertEquals(100_000L, balance("ACC-B"));
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals(20L, summary.transfers());
        assertEquals(40L, summary.ledgerEntries());
    }

    @Test
    @Timeout(60)
    void parallelRequestsWithTheSameKeyCreateExactlyOneTransfer() throws Exception {
        int tasks = 12;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<TransferMoneyUseCase.Result>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return move("key-same-0001", "ACC-A", "ACC-B", 10_000);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            go.countDown();
            int replays = 0;
            for (Future<TransferMoneyUseCase.Result> future : futures) {
                if (future.get(30, TimeUnit.SECONDS).replayed()) {
                    replays++;
                }
            }
            assertEquals(tasks - 1, replays, "one execution and the others replays");
        } finally {
            pool.shutdownNow();
        }
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(1L, transferAdapter.countTransfers());
        assertEquals(2L, ledgerAdapter.countEntries());
    }

    @Test
    @Timeout(60)
    void theAuditSeesOnlyStatesBetweenTransfersWhileTransfersRun() throws Exception {
        int writers = 2;
        int perWriter = 150;
        ExecutorService pool = Executors.newFixedThreadPool(writers + 1);
        CountDownLatch go = new CountDownLatch(1);
        AtomicBoolean writersFinished = new AtomicBoolean(false);
        try {
            List<Future<Integer>> writerFutures = new ArrayList<>();
            for (int w = 0; w < writers; w++) {
                int writer = w;
                writerFutures.add(pool.submit(() -> {
                    go.await();
                    for (int i = 0; i < perWriter; i++) {
                        String key = String.format("w%d-%05d", writer, i);
                        if (writer == 0) {
                            move(key, "ACC-A", "ACC-B", 1);
                        } else {
                            move(key, "ACC-B", "ACC-A", 1);
                        }
                    }
                    return perWriter;
                }));
            }
            Future<Integer> reader = pool.submit(() -> {
                go.await();
                int audits = 0;
                while (!writersFinished.get()) {
                    assertTrue(audit.summary().balanced(), "the audit must never see a half-applied transfer");
                    audits++;
                    // The global lock is not fair: without a yield this tight loop could keep barging in front of the writers.
                    Thread.yield();
                }
                return audits;
            });
            go.countDown();
            for (Future<Integer> future : writerFutures) {
                assertEquals(perWriter, future.get(40, TimeUnit.SECONDS));
            }
            writersFinished.set(true);
            assertTrue(reader.get(20, TimeUnit.SECONDS) >= 0);
        } finally {
            writersFinished.set(true);
            pool.shutdownNow();
        }
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals((long) writers * perWriter, summary.transfers());
    }
}
