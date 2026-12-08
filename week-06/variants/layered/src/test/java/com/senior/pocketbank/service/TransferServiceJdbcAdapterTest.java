package com.senior.pocketbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.pocketbank.config.LabFaultPoint;
import com.senior.pocketbank.model.AccountNotFoundException;
import com.senior.pocketbank.model.AuditSummary;
import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.IdempotencyKeyReusedException;
import com.senior.pocketbank.model.IdempotencyRaceException;
import com.senior.pocketbank.model.InjectedFailureException;
import com.senior.pocketbank.model.InsufficientFundsException;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.TransferCommand;
import com.senior.pocketbank.model.TransferNotFoundException;
import com.senior.pocketbank.model.TransferRecord;
import com.senior.pocketbank.model.TransferResult;
import com.senior.pocketbank.repository.TransferRepository;

/**
 * Tests of {@link TransferService} against the REAL PostgreSQL database (role: service test; skipped unless the
 * environment variable {@code PB_DB_PASSWORD} is set and the database of {@code scripts/db-up.sh} answers).
 *
 * <p>Why a database is needed in this variant, honestly: {@code TransferService} depends on three concrete repository
 * classes that need a {@code JdbcClient}, and its rollback is the JDBC transaction behind a declarative
 * {@code @Transactional} proxy. There is no port to fake and no memory adapter, so the rules (lock order, funds,
 * idempotency, rollback) can only be exercised end to end. The inner-ring variants test the same rules in milliseconds
 * with hand-written fakes. The Spring context is shared with {@code VariantContractTest} and {@code JdbcAdapterTest}.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pocketbank.persistence=jdbc", "pocketbank.lab.enabled=true"})
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class TransferServiceJdbcAdapterTest {

    @Autowired
    private TransferService service;
    @Autowired
    private AccountService accountService;
    @Autowired
    private AuditService auditService;
    @Autowired
    private TransferRepository transfers;
    @Autowired
    private LabFaultPoint faultPoint;

    @BeforeEach
    void resetFixture() {
        accountService.resetFixture();
        faultPoint.setFailureAt(FailurePoint.NONE);
    }

    @AfterEach
    void disarm() {
        faultPoint.setFailureAt(FailurePoint.NONE);
    }

    private static TransferCommand command(String key, String from, String to, long amount) {
        return new TransferCommand(key, from, to, amount);
    }

    private long balance(String id) {
        return accountService.get(id).balanceMinor();
    }

    private void assertUntouched(String context) {
        assertEquals(100000L, balance("ACC-A"), context + ": ACC-A");
        assertEquals(100000L, balance("ACC-B"), context + ": ACC-B");
        assertEquals(0L, transfers.count(), context + ": no transfer row");
        assertTrue(accountService.ledger("ACC-A").isEmpty(), context + ": ACC-A ledger empty");
        assertTrue(accountService.ledger("ACC-B").isEmpty(), context + ": ACC-B ledger empty");
        AuditSummary audit = auditService.summary();
        assertTrue(audit.balanced(), context + ": audit balanced");
        assertEquals(0L, audit.transfers(), context + ": audit transfers");
    }

    @Test
    void transferServiceIsADeclarativeTransactionProxy() {
        assertTrue(AopUtils.isAopProxy(service), "@Transactional is applied through a proxy around TransferService");
    }

    @Test
    void theStandardTransferMovesMoneyAndWritesTheStoredRecordAndTwoLedgerLines() {
        TransferResult result = service.transfer(command("service-key-0001", "ACC-A", "ACC-B", 10000L));

        assertFalse(result.replayed());
        TransferRecord record = result.transfer();
        assertEquals("TRF-000001", record.id());
        assertEquals(90000L, record.fromBalanceMinor());
        assertEquals(110000L, record.toBalanceMinor());
        assertEquals(90000L, balance("ACC-A"));
        assertEquals(110000L, balance("ACC-B"));
        assertEquals(List.of(new LedgerEntry("TRF-000001", Direction.DEBIT, 10000L, 90000L)), accountService.ledger("ACC-A"));
        assertEquals(List.of(new LedgerEntry("TRF-000001", Direction.CREDIT, 10000L, 110000L)), accountService.ledger("ACC-B"));
        AuditSummary audit = auditService.summary();
        assertTrue(audit.balanced());
        assertEquals(200000L, audit.totalMinor());
        assertEquals(1L, audit.transfers());
        assertEquals(2L, audit.ledgerEntries());
        assertEquals(record, service.find("TRF-000001"));
    }

    @Test
    void aTransferOfExactlyTheBalanceSucceedsAndOneUnitMoreIsRefused() {
        assertThrows(InsufficientFundsException.class,
                () -> service.transfer(command("service-key-0002", "ACC-A", "ACC-B", 100001L)));
        assertUntouched("insufficient funds");
        service.transfer(command("service-key-0002", "ACC-A", "ACC-B", 100000L));
        assertEquals(0L, balance("ACC-A"));
        assertEquals(200000L, balance("ACC-B"));
    }

    @Test
    void unknownAndIllFormedAccountsAreNotFoundAndNothingChanges() {
        assertThrows(AccountNotFoundException.class, () -> service.transfer(command("service-key-0003", "ACC-Z", "ACC-B", 100L)));
        assertThrows(AccountNotFoundException.class, () -> service.transfer(command("service-key-0003", "ACC-A", "ACC-Z", 100L)));
        assertThrows(AccountNotFoundException.class, () -> service.transfer(command("service-key-0003", "bad_id", "ACC-B", 100L)));
        assertUntouched("unknown accounts");
    }

    @Test
    void aFailureAfterTheDebitRollsEverythingBackAndTheSameKeyWorksAfterwards() {
        faultPoint.setFailureAt(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class,
                () -> service.transfer(command("service-key-0004", "ACC-A", "ACC-B", 10000L)));
        assertUntouched("after AFTER_DEBIT");

        faultPoint.setFailureAt(FailurePoint.NONE);
        TransferResult retry = service.transfer(command("service-key-0004", "ACC-A", "ACC-B", 10000L));
        assertFalse(retry.replayed(), "no key was stored by the failed attempt");
        assertEquals(90000L, balance("ACC-A"));
    }

    @Test
    void aFailureAfterTheCreditRollsEverythingBackIncludingTheTransferRowAndTheLedger() {
        faultPoint.setFailureAt(FailurePoint.AFTER_CREDIT);
        assertThrows(InjectedFailureException.class,
                () -> service.transfer(command("service-key-0005", "ACC-A", "ACC-B", 10000L)));
        assertUntouched("after AFTER_CREDIT");

        faultPoint.setFailureAt(FailurePoint.NONE);
        TransferResult retry = service.transfer(command("service-key-0005", "ACC-A", "ACC-B", 10000L));
        assertFalse(retry.replayed());
        assertEquals(110000L, balance("ACC-B"));
        assertEquals(1L, transfers.count());
    }

    @Test
    void validationErrorsStillWinOverAnArmedFailure() {
        faultPoint.setFailureAt(FailurePoint.AFTER_DEBIT);
        assertThrows(InsufficientFundsException.class,
                () -> service.transfer(command("service-key-0006", "ACC-A", "ACC-B", 100001L)));
        assertThrows(AccountNotFoundException.class,
                () -> service.transfer(command("service-key-0006", "ACC-Z", "ACC-B", 100L)));
        faultPoint.setFailureAt(FailurePoint.NONE);
        assertUntouched("armed failure and validation errors");
    }

    @Test
    void theSameKeyWithTheSameRequestIsAReplayThatMovesNoMoney() {
        TransferResult first = service.transfer(command("service-key-0007", "ACC-A", "ACC-B", 10000L));
        TransferResult replay = service.transfer(command("service-key-0007", "ACC-A", "ACC-B", 10000L));

        assertFalse(first.replayed());
        assertTrue(replay.replayed());
        assertEquals(first.transfer(), replay.transfer(), "the replay returns the stored record");
        assertEquals(90000L, balance("ACC-A"));
        assertEquals(1L, transfers.count());
        assertEquals(2L, auditService.summary().ledgerEntries());
    }

    @Test
    void aReplayStillAnswersAfterTheAccountWasEmptied() {
        TransferResult first = service.transfer(command("service-key-0008", "ACC-A", "ACC-B", 100000L));
        TransferResult replay = service.transfer(command("service-key-0008", "ACC-A", "ACC-B", 100000L));
        assertTrue(replay.replayed(), "the idempotency lookup comes before the funds check");
        assertEquals(first.transfer(), replay.transfer());
        assertEquals(0L, balance("ACC-A"));
    }

    @Test
    void theSameKeyWithAnotherRequestIsRefusedAndMovesNoMoney() {
        service.transfer(command("service-key-0009", "ACC-A", "ACC-B", 10000L));
        assertThrows(IdempotencyKeyReusedException.class,
                () -> service.transfer(command("service-key-0009", "ACC-A", "ACC-B", 5000L)));
        assertThrows(IdempotencyKeyReusedException.class,
                () -> service.transfer(command("service-key-0009", "ACC-B", "ACC-A", 10000L)));
        assertEquals(90000L, balance("ACC-A"));
        assertEquals(1L, transfers.count());
    }

    @Test
    void findAnswersNotFoundForUnknownAndIllFormedIds() {
        assertThrows(TransferNotFoundException.class, () -> service.find("TRF-999999"));
        assertThrows(TransferNotFoundException.class, () -> service.find("abc"));
    }

    @Test
    void replayAfterRaceReturnsTheWinnersTransferAndRefusesAnotherRequest() {
        TransferResult winner = service.transfer(command("service-key-0010", "ACC-A", "ACC-B", 10000L));

        TransferResult replay = service.replayAfterRace(command("service-key-0010", "ACC-A", "ACC-B", 10000L));
        assertTrue(replay.replayed());
        assertEquals(winner.transfer(), replay.transfer());
        assertThrows(IdempotencyKeyReusedException.class,
                () -> service.replayAfterRace(command("service-key-0010", "ACC-A", "ACC-B", 1L)));
        assertThrows(IllegalStateException.class,
                () -> service.replayAfterRace(command("service-key-0011", "ACC-A", "ACC-B", 1L)),
                "a race without a stored winner is a defect, not a replay");
    }

    @Test
    @Timeout(value = 90, unit = TimeUnit.SECONDS)
    void twoThreadsTransferringInOppositeDirectionsLockInTheSameOrderAndNeverDeadlock() throws Exception {
        int rounds = 25;
        CyclicBarrier together = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> forward = pool.submit(() -> runRounds(together, "ACC-A", "ACC-B", "ab", rounds));
            Future<?> backward = pool.submit(() -> runRounds(together, "ACC-B", "ACC-A", "ba", rounds));
            forward.get(60, TimeUnit.SECONDS);
            backward.get(60, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100000L, balance("ACC-A"), "equal opposite transfers cancel out");
        assertEquals(100000L, balance("ACC-B"));
        AuditSummary audit = auditService.summary();
        assertTrue(audit.balanced());
        assertEquals(2L * rounds, audit.transfers());
    }

    @Test
    @Timeout(value = 90, unit = TimeUnit.SECONDS)
    void parallelRequestsWithTheSameKeyExecuteExactlyOnceAndTheRestAreReplays() throws Exception {
        int threads = 4;
        CyclicBarrier together = new CyclicBarrier(threads);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<TransferResult> results = new ArrayList<>();
        try {
            List<Future<TransferResult>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<TransferResult> task = () -> {
                    awaitBarrier(together);
                    TransferCommand command = command("service-key-race1", "ACC-A", "ACC-B", 10000L);
                    try {
                        return service.transfer(command);
                    } catch (IdempotencyRaceException race) {
                        return service.replayAfterRace(command);
                    }
                };
                futures.add(pool.submit(task));
            }
            for (Future<TransferResult> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
        long executed = results.stream().filter(r -> !r.replayed()).count();
        assertEquals(1L, executed, "exactly one request executes the transfer");
        assertEquals(threads, results.size());
        for (TransferResult r : results) {
            assertEquals(results.get(0).transfer(), r.transfer(), "everybody sees the winner's record");
        }
        assertEquals(90000L, balance("ACC-A"), "the money moved once");
        assertEquals(110000L, balance("ACC-B"));
        assertEquals(1L, transfers.count());
        assertTrue(auditService.summary().balanced());
    }

    /** One worker: both workers meet at the barrier before every round, so the two directions really overlap. */
    private void runRounds(CyclicBarrier together, String from, String to, String tag, int rounds) {
        for (int i = 0; i < rounds; i++) {
            awaitBarrier(together);
            service.transfer(command("order-" + tag + "-" + i, from, to, 100L));
        }
    }

    private static void awaitBarrier(CyclicBarrier barrier) {
        try {
            barrier.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted at the barrier", e);
        } catch (java.util.concurrent.BrokenBarrierException | TimeoutException e) {
            throw new IllegalStateException("the other worker did not arrive: it probably failed", e);
        }
    }
}
